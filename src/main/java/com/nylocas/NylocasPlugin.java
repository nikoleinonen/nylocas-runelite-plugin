package com.nylocas;

import com.google.gson.Gson;
import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.inject.Inject;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.FontType;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.loottracker.LootReceived;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.DrawManager;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ColorUtil;
import net.runelite.client.util.Filepath;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;
import okhttp3.OkHttpClient;

@Slf4j
@PluginDescriptor(
	name = "Nylocas Clan Events",
	description = "Shows your team's nylocas.com event board and can automatically submit proof images of your drops.",
	internalName = "nylocas-clan-events"
)
public class NylocasPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private DrawManager drawManager;

	@Inject
	private ItemManager itemManager;

	@Inject
	private OkHttpClient okHttpClient;

	@Inject
	private Gson gson;

	@Inject
	private NylocasConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private RuneLiteConfig runeLiteConfig;

	@Inject
	private ScheduledExecutorService executor;

	private NavigationButton navButton;
	private EventOverlay overlay;
	private volatile EventPanel panel;
	private volatile boolean running;
	private EventBoardClient boardClient;
	private EventWebsocket websocket;
	private ProofCapture proofs;
	private DropAnnouncer drops;
	private final AtomicInteger sessionGeneration = new AtomicInteger();
	private volatile boolean proofsStopped;
	private volatile ScheduledFuture<?> eventEndTask;
	private volatile ScheduledFuture<?> eventStartTask;
	private volatile ScheduledFuture<?> revealTask;
	private final AtomicInteger revealGeneration = new AtomicInteger();
	private boolean revealRetried;
	private volatile ScheduledFuture<?> startRefreshTask;
	private final AtomicInteger startRefreshGeneration = new AtomicInteger();
	private String raidChatName;
	private long raidChatAt;
	private final Map<String, CompletionSeen> completionCounts = new HashMap<>();
	private final Map<String, Long> submittedCapes = new HashMap<>();
	private boolean loggingIn;
	private boolean awaitLogin;
	private volatile boolean loginScreen;
	private boolean syncingOverlayFont;
	private boolean overlayFontReset;
	private boolean syncingOverlayColor;
	private boolean overlayColorReset;

	@Provides
	NylocasConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(NylocasConfig.class);
	}

	@Override
	protected void startUp() throws Exception
	{
		running = true;
		migrateConfig();
		syncOverlayFont();
		syncOverlayColor();
		loginScreen = client.getGameState() == GameState.LOGIN_SCREEN;
		boardClient = new EventBoardClient(okHttpClient, gson, clientThread, itemManager, this::localPlayerName);
		if (drops == null)
		{
			drops = new DropAnnouncer(okHttpClient, gson);
		}
		WebsocketFrames frames = new WebsocketFrames(config, () -> running, () -> panel, () -> boardClient, this::chat, drops::consume);
		websocket = new EventWebsocket(okHttpClient, gson, executor, this, frames);
		proofs = new ProofCapture(client, clientThread, drawManager, executor, okHttpClient, gson, this::sessionGeneration, this::eventAfterEnd, this::onProofEventEnded, (target, submitted) -> chatOwnDrops(List.of(target), submitted), new ProofCapture.Reservations()
		{
			@Override
			public void release(long tileId, String itemKey)
			{
				boardClient.releaseReservation(tileId, itemKey);
			}

			@Override
			public void acknowledge(long tileId, String itemKey)
			{
				boardClient.acknowledgeReservation(tileId, itemKey);
			}
		});
		boardClient.start();
		proofs.start();
		overlay = new EventOverlay(config, this);
		overlayManager.add(overlay);
		BufferedImage icon = ImageUtil.loadImageResource(getClass(), "sidebar.png");
		panel = new EventPanel(this);
		navButton = NavigationButton.builder()
			.tooltip("Nylocas Clan Events")
			.icon(icon)
			.priority(10)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
		log.debug("Nylocas started");
	}

	@Override
	protected void shutDown() throws Exception
	{
		running = false;
		loggingIn = false;
		awaitLogin = false;
		cancelEventEnd();
		cancelEventStart();
		cancelStartRefresh();
		if (overlay != null)
		{
			overlayManager.remove(overlay);
			overlay = null;
		}
		if (websocket != null)
		{
			websocket.stop();
		}
		if (boardClient != null)
		{
			boardClient.stop();
		}
		if (proofs != null)
		{
			proofs.stop();
		}
		raidChatName = null;
		submittedCapes.clear();
		EventPanel current = panel;
		panel = null;
		if (current != null)
		{
			current.stop();
		}
		if (navButton != null)
		{
			clientToolbar.removeNavigation(navButton);
			navButton = null;
		}
		syncingOverlayFont = false;
		overlayFontReset = false;
		syncingOverlayColor = false;
		overlayColorReset = false;
		log.debug("Nylocas stopped");
	}

	private void migrateConfig()
	{
		migrateWarningSettings();
		dropLegacyTeamKey();
		migrateTeamNotifications();
		migrateFirstPlaceChanges();
		unsetUnusedConfig();
	}

	private void migrateWarningSettings()
	{
		if (!hasLegacyConfig())
		{
			return;
		}
		migrateConnect();
		migrateAutoSubmit();
	}

	private boolean hasLegacyConfig()
	{
		return hasConfig("teamKey")
			|| hasConfig("connectWebsocket")
			|| hasConfig("sendDiscord")
			|| hasConfig("hidePrivateMessages")
			|| hasConfig("openChat")
			|| hasConfig("eventCode")
			|| hasConfig("receiveRank")
			|| hasConfig("eventDrop")
			|| hasConfig("receiveOwn")
			|| hasConfig("receiveOwnRejections")
			|| hasConfig("enemyEventDrop")
			|| hasConfig("receiveEnemy")
			|| hasConfig("receiveEnemyRejections");
	}

	private boolean hasConfig(String key)
	{
		return configManager.getConfiguration(NylocasConfig.GROUP, key) != null;
	}

	private void migrateConnect()
	{
		boolean enabled = WarningMigration.bothEnabled(
			configManager.getConfiguration(NylocasConfig.GROUP, NylocasConfig.CONNECT),
			configManager.getConfiguration(NylocasConfig.GROUP, "connectWebsocket"));
		if (enabled)
		{
			configManager.setConfiguration(NylocasConfig.GROUP, NylocasConfig.CONNECT, true);
			return;
		}
		configManager.unsetConfiguration(NylocasConfig.GROUP, NylocasConfig.CONNECT);
	}

	private void migrateAutoSubmit()
	{
		boolean enabled = WarningMigration.bothEnabled(
			configManager.getConfiguration(NylocasConfig.GROUP, "submitProofs"),
			configManager.getConfiguration(NylocasConfig.GROUP, "sendDiscord"));
		if (enabled)
		{
			configManager.setConfiguration(NylocasConfig.GROUP, "submitProofs", true);
			return;
		}
		configManager.unsetConfiguration(NylocasConfig.GROUP, "submitProofs");
	}

	private void dropLegacyTeamKey()
	{
		String teamKey = configManager.getConfiguration(NylocasConfig.GROUP, "teamKey");
		if (teamKey == null)
		{
			return;
		}
		if (LegacyTeamKey.shouldCopy(teamKey, configManager.getConfiguration(NylocasConfig.GROUP, NylocasConfig.PLUGIN_KEY)))
		{
			configManager.setConfiguration(NylocasConfig.GROUP, NylocasConfig.PLUGIN_KEY, LegacyTeamKey.copiedPluginKey(teamKey));
		}
		configManager.unsetConfiguration(NylocasConfig.GROUP, "teamKey");
	}

	private void migrateTeamNotifications()
	{
		migrateTeamNotifications(
			NylocasConfig.OWN_TEAM_NOTIFICATIONS,
			"eventDrop",
			"receiveOwn",
			"receiveOwnRejections");
		migrateTeamNotifications(
			NylocasConfig.ENEMY_TEAM_NOTIFICATIONS,
			"enemyEventDrop",
			"receiveEnemy",
			"receiveEnemyRejections");
	}

	private void migrateTeamNotifications(String newKey, String... oldKeys)
	{
		String[] oldValues = new String[oldKeys.length];
		for (int i = 0; i < oldKeys.length; i++)
		{
			oldValues[i] = configManager.getConfiguration(NylocasConfig.GROUP, oldKeys[i]);
		}
		if (!NotificationMigration.foundOld(oldValues))
		{
			return;
		}
		configManager.setConfiguration(NylocasConfig.GROUP, newKey, NotificationMigration.combinedEnabled(oldValues));
		for (String oldKey : oldKeys)
		{
			configManager.unsetConfiguration(NylocasConfig.GROUP, oldKey);
		}
	}

	private void migrateFirstPlaceChanges()
	{
		String value = configManager.getConfiguration(NylocasConfig.GROUP, "receiveRank");
		if (value == null)
		{
			return;
		}
		configManager.setConfiguration(NylocasConfig.GROUP, NylocasConfig.FIRST_PLACE_CHANGES, NotificationMigration.firstPlaceChanges(value));
		configManager.unsetConfiguration(NylocasConfig.GROUP, "receiveRank");
	}

	private void unsetUnusedConfig()
	{
		unsetUnusedConfig("connectWebsocket");
		unsetUnusedConfig("sendDiscord");
		unsetUnusedConfig("hidePrivateMessages");
		unsetUnusedConfig("openChat");
		unsetUnusedConfig("eventCode");
	}

	private void unsetUnusedConfig(String key)
	{
		if (configManager.getConfiguration(NylocasConfig.GROUP, key) != null)
		{
			configManager.unsetConfiguration(NylocasConfig.GROUP, key);
		}
	}

	Font overlayFont()
	{
		FontType type = OverlayFont.chosen(config.overlayFontOverride(), config.overlayFont(), runeLiteConfig.interfaceFont());
		return type == null ? null : type.getFont();
	}

	private void onOverlayFontChanged(String newValue)
	{
		if (syncingOverlayFont)
		{
			return;
		}
		if (newValue == null)
		{
			overlayFontReset = true;
			setOverlayFontOverride(false);
			return;
		}
		if (overlayFontReset)
		{
			overlayFontReset = false;
			syncOverlayFont();
			return;
		}
		if (!config.overlayFontOverride() && !OverlayFont.same(config.overlayFont(), runeLiteConfig.interfaceFont()))
		{
			setOverlayFontOverride(true);
		}
	}

	private void setOverlayFontOverride(boolean override)
	{
		if (config.overlayFontOverride() == override)
		{
			return;
		}
		configManager.setConfiguration(NylocasConfig.GROUP, NylocasConfig.OVERLAY_FONT_OVERRIDE, override);
	}

	private void syncOverlayFont()
	{
		FontType clientFont = runeLiteConfig.interfaceFont();
		OverlayFont.setInterfaceFont(clientFont);
		if (!running || config.overlayFontOverride())
		{
			return;
		}
		if (configManager.getConfiguration(NylocasConfig.GROUP, NylocasConfig.OVERLAY_FONT) != null
			&& OverlayFont.same(config.overlayFont(), clientFont))
		{
			return;
		}
		syncingOverlayFont = true;
		try
		{
			configManager.setConfiguration(NylocasConfig.GROUP, NylocasConfig.OVERLAY_FONT, clientFont);
		}
		finally
		{
			syncingOverlayFont = false;
		}
	}

	Color overlayColor()
	{
		return OverlayColor.chosen(config.overlayColorOverride(), config.overlayColor(), runeLiteConfig.overlayBackgroundColor());
	}

	private void onOverlayColorChanged(String newValue)
	{
		if (syncingOverlayColor)
		{
			return;
		}
		if (newValue == null)
		{
			overlayColorReset = true;
			setOverlayColorOverride(false);
			return;
		}
		if (overlayColorReset)
		{
			overlayColorReset = false;
			syncOverlayColor();
			return;
		}
		if (!config.overlayColorOverride() && !OverlayColor.same(config.overlayColor(), runeLiteConfig.overlayBackgroundColor()))
		{
			setOverlayColorOverride(true);
		}
	}

	private void setOverlayColorOverride(boolean override)
	{
		if (config.overlayColorOverride() == override)
		{
			return;
		}
		configManager.setConfiguration(NylocasConfig.GROUP, NylocasConfig.OVERLAY_COLOR_OVERRIDE, override);
	}

	private void syncOverlayColor()
	{
		Color clientColor = runeLiteConfig.overlayBackgroundColor();
		OverlayColor.setClientColor(clientColor);
		if (!running || config.overlayColorOverride())
		{
			return;
		}
		if (configManager.getConfiguration(NylocasConfig.GROUP, NylocasConfig.OVERLAY_COLOR) != null
			&& OverlayColor.same(config.overlayColor(), clientColor))
		{
			return;
		}
		syncingOverlayColor = true;
		try
		{
			configManager.setConfiguration(NylocasConfig.GROUP, NylocasConfig.OVERLAY_COLOR, clientColor);
		}
		finally
		{
			syncingOverlayColor = false;
		}
	}

	String pluginKey()
	{
		String key = config.pluginKey();
		return key == null ? "" : key.trim();
	}

	boolean connectAllowed()
	{
		return config.connect();
	}

	void clearPluginKey()
	{
		String key = pluginKey();
		if (key.isEmpty())
		{
			return;
		}
		configManager.unsetConfiguration(NylocasConfig.GROUP, NylocasConfig.PLUGIN_KEY);
		clearVisibleEndedKey(key);
	}

	private void clearVisibleEndedKey(String endedKey)
	{
		for (Window window : Window.getWindows())
		{
			clearVisibleEndedKey(window, endedKey);
		}
	}

	private void clearVisibleEndedKey(Component component, String endedKey)
	{
		if (component instanceof JPasswordField)
		{
			JPasswordField field = (JPasswordField) component;
			if (endedKey.equals(new String(field.getPassword())))
			{
				field.setText("");
			}
		}
		else if (component instanceof JTextComponent)
		{
			JTextComponent field = (JTextComponent) component;
			if (endedKey.equals(field.getText()))
			{
				field.setText("");
			}
		}
		if (component instanceof Container)
		{
			for (Component child : ((Container) component).getComponents())
			{
				clearVisibleEndedKey(child, endedKey);
			}
		}
	}

	String eventCode()
	{
		EventBoardClient current = boardClient;
		return current == null ? "" : current.eventCode();
	}

	boolean eventLoaded()
	{
		EventBoardClient current = boardClient;
		return current != null && current.eventLoaded();
	}

	boolean eventStarted()
	{
		EventBoardClient current = boardClient;
		return current != null && current.eventStarted();
	}

	Instant eventStartsAt()
	{
		EventBoardClient current = boardClient;
		return current == null ? null : current.startsAt();
	}

	Instant eventEndsAt()
	{
		EventBoardClient current = boardClient;
		return current == null ? null : current.endsAt();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		boolean screen = state == GameState.LOGIN_SCREEN;
		if (screen != loginScreen)
		{
			loginScreen = screen;
			if (!screen)
			{
				SwingUtilities.invokeLater(this::refreshSessionButton);
			}
		}
		if (state == GameState.LOGGING_IN)
		{
			loggingIn = true;
			awaitLogin = false;
			return;
		}
		if (state == GameState.LOGGED_IN && loggingIn)
		{
			loggingIn = false;
			awaitLogin = true;
			return;
		}
		if (state == GameState.LOGIN_SCREEN)
		{
			loggingIn = false;
			awaitLogin = false;
			if (websocket != null && websocket.isRunning())
			{
				websocket.stop();
			}
			SwingUtilities.invokeLater(this::onLogout);
			return;
		}
		if (state == GameState.HOPPING)
		{
			loggingIn = false;
			awaitLogin = false;
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (!awaitLogin || !running || client.getLocalPlayer() == null)
		{
			return;
		}
		awaitLogin = false;
		onLogin();
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		if (!running)
		{
			return;
		}
		migrateConfig();
		SwingUtilities.invokeLater(this::refreshPanelSetup);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (RuneLiteConfig.GROUP_NAME.equals(event.getGroup()))
		{
			if ("interfaceFontType".equals(event.getKey()))
			{
				syncOverlayFont();
			}
			else if ("overlayBackgroundColor".equals(event.getKey()))
			{
				syncOverlayColor();
			}
			return;
		}
		if (!NylocasConfig.GROUP.equals(event.getGroup()))
		{
			return;
		}
		if (NylocasConfig.OVERLAY_FONT.equals(event.getKey()))
		{
			onOverlayFontChanged(event.getNewValue());
			return;
		}
		if (NylocasConfig.OVERLAY_FONT_OVERRIDE.equals(event.getKey()))
		{
			if (!config.overlayFontOverride())
			{
				syncOverlayFont();
			}
			return;
		}
		if (NylocasConfig.OVERLAY_COLOR.equals(event.getKey()))
		{
			onOverlayColorChanged(event.getNewValue());
			return;
		}
		if (NylocasConfig.OVERLAY_COLOR_OVERRIDE.equals(event.getKey()))
		{
			if (!config.overlayColorOverride())
			{
				syncOverlayColor();
			}
			return;
		}
		if (NylocasConfig.PLUGIN_KEY.equals(event.getKey()))
		{
			SwingUtilities.invokeLater(this::refreshPanelSetup);
			return;
		}
		if (NylocasConfig.CONNECT.equals(event.getKey()))
		{
			SwingUtilities.invokeLater(this::refreshPanelSetup);
		}
	}

	private void refreshPanelSetup()
	{
		EventPanel current = panel;
		if (running && current != null)
		{
			current.onSetupChanged();
		}
	}

	private void refreshSessionButton()
	{
		EventPanel current = panel;
		if (running && current != null)
		{
			current.onLoginScreenChanged();
		}
	}

	private void onLogout()
	{
		EventPanel current = panel;
		if (running && current != null)
		{
			current.loggedOut();
		}
	}

	boolean fetchEvent(String key, EventPanel panel)
	{
		return boardClient.fetch(key, panel, config.connect());
	}

	boolean fetchFreshEvent(String key, EventPanel panel)
	{
		return boardClient.fetchFresh(key, panel, config.connect());
	}

	boolean fetchForReconnect(String key, EventPanel panel)
	{
		return boardClient.fetchForReconnect(key, panel, config.connect());
	}

	void refetchForReconnect()
	{
		EventPanel current = panel;
		if (!running || current == null)
		{
			return;
		}
		current.refetchForReconnect();
	}

	void socketRefetchFailed()
	{
		if (websocket != null)
		{
			websocket.retryReconnect();
		}
	}

	boolean atLoginScreen()
	{
		return loginScreen;
	}

	void refreshEvent(int refreshTicket)
	{
		if (boardClient != null)
		{
			boardClient.refresh(panel, refreshTicket);
		}
	}

	void refreshEventAtStart(int refreshTicket)
	{
		if (boardClient != null)
		{
			boardClient.refreshAtStart(panel, refreshTicket);
		}
	}

	void refreshEventAtReveal(int refreshTicket)
	{
		if (boardClient != null)
		{
			boardClient.refreshAtReveal(panel, refreshTicket);
		}
	}

	private String teamName()
	{
		return boardClient == null || boardClient.teamName() == null ? "" : boardClient.teamName();
	}

	List<EventTeam> teams()
	{
		return boardClient == null ? List.of() : boardClient.teams();
	}

	long ownTeamId()
	{
		return boardClient == null ? 0 : boardClient.ownTeamId();
	}

	boolean isOwnTeam(long teamId, String name)
	{
		return boardClient != null && boardClient.isOwnTeam(teamId, name);
	}

	EventTeam team(long teamId)
	{
		return boardClient == null ? null : boardClient.team(teamId);
	}

	List<EventTile> viewTiles(long teamId)
	{
		return boardClient == null ? List.of() : boardClient.viewTiles(teamId);
	}

	void scheduleBoardReveal(EventBoard board)
	{
		int ticket = revealGeneration.incrementAndGet();
		ScheduledFuture<?> previous = revealTask;
		revealTask = null;
		if (previous != null)
		{
			previous.cancel(false);
		}
		if (!running || board == null || !board.boardHidden)
		{
			revealRetried = false;
			return;
		}
		Instant at = EventTime.parse(board.boardVisibleAt);
		if (at == null)
		{
			return;
		}
		long delay = Duration.between(Instant.now(), at).toMillis();
		if (delay <= 0)
		{
			if (revealRetried)
			{
				return;
			}
			revealRetried = true;
			delay = 4000;
		}
		else
		{
			revealRetried = false;
		}
		boolean retry = revealRetried;
		revealTask = executor.schedule(() ->
		{
			if (ticket != revealGeneration.get())
			{
				return;
			}
			SwingUtilities.invokeLater(() ->
			{
				EventPanel current = panel;
				if (running && ticket == revealGeneration.get() && current != null)
				{
					if (retry)
					{
						current.reloadHiddenBoardRetry();
					}
					else
					{
						current.reloadHiddenBoard();
					}
				}
			});
		}, delay, TimeUnit.MILLISECONDS);
	}

	private void cancelBoardReveal()
	{
		revealRetried = false;
		revealGeneration.incrementAndGet();
		ScheduledFuture<?> task = revealTask;
		revealTask = null;
		if (task != null)
		{
			task.cancel(false);
		}
	}

	void scheduleStartRefresh(EventBoard board)
	{
		int ticket = startRefreshGeneration.incrementAndGet();
		ScheduledFuture<?> previous = startRefreshTask;
		startRefreshTask = null;
		if (previous != null)
		{
			previous.cancel(false);
		}
		if (!running || board == null || !board.needsStartRefresh(Instant.now()))
		{
			return;
		}
		Instant at = EventTime.parse(board.startsAt);
		if (at == null)
		{
			return;
		}
		long delay = Math.max(0L, Duration.between(Instant.now(), at).toMillis());
		startRefreshTask = executor.schedule(() ->
		{
			if (ticket != startRefreshGeneration.get())
			{
				return;
			}
			SwingUtilities.invokeLater(() ->
			{
				EventPanel current = panel;
				if (!running || ticket != startRefreshGeneration.get() || current == null)
				{
					return;
				}
				if (boardClient != null && boardClient.beforeStart())
				{
					scheduleStartRefresh(board);
					return;
				}
				current.reloadStartBoard();
			});
		}, delay, TimeUnit.MILLISECONDS);
	}

	private void cancelStartRefresh()
	{
		startRefreshGeneration.incrementAndGet();
		ScheduledFuture<?> task = startRefreshTask;
		startRefreshTask = null;
		if (task != null)
		{
			task.cancel(false);
		}
	}

	void endSession()
	{
		sessionGeneration.incrementAndGet();
		cancelEventEnd();
		cancelEventStart();
		cancelBoardReveal();
		cancelStartRefresh();
		if (proofs != null)
		{
			proofs.cancelUploads();
		}
		if (drops != null)
		{
			drops.clear();
		}
		if (websocket != null)
		{
			websocket.stop();
		}
		if (boardClient != null)
		{
			boardClient.clearSession();
		}
		submittedCapes.clear();
	}

	void noteSession(EventBoard event)
	{
		int ticket = sessionGeneration.incrementAndGet();
		proofsStopped = false;
		scheduleEventEnd(event == null ? null : event.endsAt, ticket);
		scheduleEventStart(event == null ? null : event.startsAt, ticket);
	}

	void websocketEnded(boolean eventOver)
	{
		if (!running)
		{
			return;
		}
		if (eventOver)
		{
			proofsStopped = true;
			endEventSession(ProofErrors.EVENT_ENDED);
			return;
		}
		EventPanel current = panel;
		if (current != null)
		{
			current.markDisconnected();
		}
	}

	void openWebsocket(EventBoard event)
	{
		if (websocket == null || event == null)
		{
			return;
		}
		websocket.open(pluginKey(), event.startsAt, event.endsAt);
	}

	private void onLocalEventEnd(int ticket)
	{
		if (!running || ticket != sessionGeneration.get())
		{
			return;
		}
		proofsStopped = true;
		if (websocket != null && websocket.isRunning())
		{
			return;
		}
		endEventSession(ProofErrors.EVENT_ENDED);
	}

	private void onProofEventEnded(int session)
	{
		if (!running || session != sessionGeneration.get())
		{
			return;
		}
		proofsStopped = true;
		if (websocket != null && websocket.isRunning())
		{
			return;
		}
		endEventSession(ProofErrors.EVENT_ENDED);
	}

	void pluginKeyRejected()
	{
		if (!running)
		{
			return;
		}
		proofsStopped = true;
		endEventSession(ColorUtil.wrapWithColorTag(ProofErrors.KEY_REJECTED, Color.RED));
	}

	private void endEventSession(String line)
	{
		SwingUtilities.invokeLater(() ->
		{
			if (!running)
			{
				return;
			}
			EventPanel current = panel;
			if (current == null || !current.disconnectIfActive())
			{
				return;
			}
			chat(ProofErrors.EVENT_ENDED.equals(line) ? ColorUtil.wrapWithColorTag(line, Color.RED) : line);
			if (ProofErrors.EVENT_ENDED.equals(line))
			{
				clearPluginKey();
			}
		});
	}

	private void scheduleEventEnd(String endsAt, int ticket)
	{
		cancelEventEnd();
		Instant end = EventTime.parse(endsAt);
		if (end == null)
		{
			return;
		}
		long delay = Math.max(0L, end.toEpochMilli() - Instant.now().toEpochMilli());
		eventEndTask = executor.schedule(() -> onLocalEventEnd(ticket), delay, TimeUnit.MILLISECONDS);
	}

	private void cancelEventEnd()
	{
		ScheduledFuture<?> task = eventEndTask;
		eventEndTask = null;
		if (task != null)
		{
			task.cancel(false);
		}
	}

	private void scheduleEventStart(String startsAt, int ticket)
	{
		cancelEventStart();
		Instant start = EventTime.parse(startsAt);
		if (start == null || !EventTime.beforeStart(start, Instant.now()))
		{
			return;
		}
		long delay = Math.max(0L, start.toEpochMilli() - Instant.now().toEpochMilli());
		eventStartTask = executor.schedule(() -> onLocalEventStart(ticket), delay, TimeUnit.MILLISECONDS);
	}

	private void onLocalEventStart(int ticket)
	{
		if (!running || ticket != sessionGeneration.get())
		{
			return;
		}
		EventBoardClient current = boardClient;
		if (current == null || !current.eventLoaded())
		{
			return;
		}
		if (current.beforeStart())
		{
			Instant start = current.startsAt();
			scheduleEventStart(start == null ? null : start.toString(), ticket);
			return;
		}
		if (current.afterEnd())
		{
			return;
		}
		chat(LoginText.started());
	}

	private void cancelEventStart()
	{
		ScheduledFuture<?> task = eventStartTask;
		eventStartTask = null;
		if (task != null)
		{
			task.cancel(false);
		}
	}

	private int sessionGeneration()
	{
		return sessionGeneration.get();
	}

	boolean eventAfterEnd()
	{
		EventBoardClient current = boardClient;
		return current != null && current.afterEnd();
	}

	private void onLogin()
	{
		if (!running || !config.connect() || pluginKey().isEmpty())
		{
			return;
		}
		if (!config.autoConnect())
		{
			chat(LoginText.reminder());
			return;
		}
		EventPanel current = panel;
		if (current == null)
		{
			return;
		}
		SwingUtilities.invokeLater(current::connectOnLogin);
	}

	void announceSession(EventBoard event, boolean reconnected)
	{
		String eventName = event == null || event.eventName == null ? "" : event.eventName;
		String teamName = event == null || event.boundTeamName == null ? "" : event.boundTeamName;
		if (reconnected)
		{
			chat(LoginText.reconnected(eventName, teamName));
			return;
		}
		chat(LoginText.connected(eventName, teamName));
	}

	void announceEventEnded()
	{
		chat(ColorUtil.wrapWithColorTag(ProofErrors.EVENT_ENDED, Color.RED));
	}

	private void chat(String line)
	{
		if (line == null || Text.removeTags(line).trim().isEmpty())
		{
			return;
		}
		clientThread.invoke(() -> client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", line, null));
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() != ChatMessageType.GAMEMESSAGE)
		{
			return;
		}
		String message = Text.removeTags(event.getMessage());
		CompletionCount count = CompletionCount.parse(message);
		if (count != null)
		{
			completionCounts.put(count.name.toLowerCase(Locale.ROOT), new CompletionSeen(count.count, System.currentTimeMillis()));
		}
		String raidSource = RaidLoot.fromKillCount(message);
		if (raidSource != null)
		{
			raidChatName = raidSource;
			raidChatAt = System.currentTimeMillis();
		}
		String capeSource = WaveCape.fromKillCount(message);
		if (capeSource != null)
		{
			submitWaveCape(capeSource);
		}
	}

	@Subscribe
	public void onLootReceived(LootReceived lootReceived)
	{
		String sourceName = lootSource(lootReceived.getName());
		if (sourceName == null)
		{
			return;
		}
		List<EventTile> tiles = boardClient.matcherTiles();
		if (!TileMatch.allowsSource(tiles, sourceName))
		{
			return;
		}
		LootMatch matched = matchLoot(tiles, sourceName, lootItems(sourceName, lootReceived.getItems()));
		if (matched.drops.isEmpty())
		{
			return;
		}
		submitMatchedLoot(tiles, sourceName, matched);
	}

	private void submitWaveCape(String sourceName)
	{
		Integer capeId = WaveCape.capeId(sourceName);
		if (capeId == null || capeAlreadySubmitted(sourceName) || boardClient == null)
		{
			return;
		}
		List<EventTile> tiles = boardClient.matcherTiles();
		if (!TileMatch.allowsSource(tiles, sourceName))
		{
			return;
		}
		LootMatch matched = matchLoot(tiles, sourceName, List.of(new ItemStack(capeId, 1)));
		if (matched.drops.isEmpty())
		{
			return;
		}
		submitMatchedLoot(tiles, sourceName, matched);
	}

	private void submitMatchedLoot(List<EventTile> tiles, String sourceName, LootMatch matched)
	{
		markCapeIfMatched(sourceName, matched);
		boolean live = liveEvent();
		String pluginKey = live ? pluginKey() : "";
		long playerId = live ? EventPlayer.playerId(boardClient.players(), localPlayerName()) : 0;
		boolean uploadProofs = config.submitProofs() && live;
		List<TileMatch.MatchedDrop> reserved = List.of();
		if (uploadProofs)
		{
			reserved = reserveProofs(tiles, sourceName, matched.drops);
			if (!canUpload(reserved, pluginKey, playerId))
			{
				reserved = List.of();
				uploadProofs = false;
			}
		}
		List<TileMatch.MatchedDrop> reported = uploadProofs ? reserved : dropsOf(matched.drops);
		if (!uploadProofs)
		{
			chatOwnDrops(reported, false);
		}
		announceDrops(reported, live, playerId, pluginKey);
		captureProofs(matched.labels, sourceName, uploadProofs, reserved, reported, playerId, pluginKey);
	}

	private Collection<ItemStack> lootItems(String sourceName, Collection<ItemStack> stacks)
	{
		Integer capeId = WaveCape.capeId(sourceName);
		if (capeId == null || stacks == null || !capeAlreadySubmitted(sourceName))
		{
			return stacks;
		}
		List<ItemStack> kept = new ArrayList<>();
		for (ItemStack stack : stacks)
		{
			if (stack.getId() != capeId)
			{
				kept.add(stack);
			}
		}
		return kept;
	}

	private void markCapeIfMatched(String sourceName, LootMatch matched)
	{
		Integer capeId = WaveCape.capeId(sourceName);
		if (capeId == null)
		{
			return;
		}
		for (LootDrop drop : matched.drops)
		{
			if (drop.itemId == capeId)
			{
				submittedCapes.put(sourceName, System.currentTimeMillis());
				return;
			}
		}
	}

	private boolean capeAlreadySubmitted(String sourceName)
	{
		Long seenAt = submittedCapes.get(sourceName);
		return seenAt != null && WaveCape.isRecent(seenAt);
	}

	private LootMatch matchLoot(List<EventTile> tiles, String sourceName, Collection<ItemStack> stacks)
	{
		List<String> seen = new ArrayList<>();
		List<String> labels = new ArrayList<>();
		List<LootDrop> drops = new ArrayList<>();
		for (ItemStack stack : stacks)
		{
			String label = itemLabel(stack.getId());
			seen.add(label);
			TileMatch.MatchedDrop target = TileMatch.firstMatch(tiles, sourceName, stack.getId());
			if (target == null)
			{
				continue;
			}
			target.itemName = label;
			if (!labels.contains(label))
			{
				labels.add(label);
			}
			drops.add(new LootDrop(stack.getId(), label, target));
		}
		log.debug("Allowed source {} dropped {}", sourceName, seen);
		return new LootMatch(labels, drops);
	}

	private boolean liveEvent()
	{
		return config.connect() && !proofsStopped && !boardClient.beforeStart() && !boardClient.afterEnd();
	}

	private boolean canUpload(List<TileMatch.MatchedDrop> reserved, String pluginKey, long playerId)
	{
		if (!pluginKey.isEmpty() && playerId != 0)
		{
			return true;
		}
		proofs.releaseReservations(reserved);
		proofs.proofFailed();
		return false;
	}

	private void chatOwnDrops(List<TileMatch.MatchedDrop> targets, boolean submitted)
	{
		if (boardClient.beforeStart() || !config.ownTeamNotifications())
		{
			return;
		}
		String template = submitted ? NotificationText.OWN_DROP_SUBMITTED : NotificationText.OWN_DROP;
		for (TileMatch.MatchedDrop target : targets)
		{
			String dropName = target.itemName == null ? "" : target.itemName;
			chat(NotificationText.drop(template, teamName(), "", dropName, TileText.tileTitle(target.tile), config.ownTeamColor(), config.playerColor(), config.dropColor(), config.tileColor()));
		}
	}

	private void announceDrops(List<TileMatch.MatchedDrop> targets, boolean live, long playerId, String pluginKey)
	{
		if (!live || pluginKey.isEmpty() || playerId == 0)
		{
			return;
		}
		for (TileMatch.MatchedDrop target : targets)
		{
			drops.announce(target, playerId, pluginKey);
		}
	}

	private void captureProofs(List<String> labels, String sourceName, boolean uploadProofs, List<TileMatch.MatchedDrop> targets, List<TileMatch.MatchedDrop> discordTargets, long playerId, String pluginKey)
	{
		if (!liveEvent())
		{
			return;
		}
		boolean saveLocally = config.saveProofs();
		ProofCapture.DiscordNotice discord = discordNotice();
		if (!saveLocally && !uploadProofs && discord == null)
		{
			return;
		}
		if (discord == null)
		{
			discordTargets = List.of();
		}
		proofs.capture(this::pluginDirectory, boardClient.eventName(), labels, saveLocally, uploadProofs, targets, playerId, pluginKey, completionCount(sourceName), discord, discordTargets);
	}

	private Filepath pluginDirectory() throws IOException
	{
		return getPluginDirectory();
	}

	private String itemLabel(int itemId)
	{
		String label = boardClient.itemName(itemId);
		return label == null ? Integer.toString(itemId) : label;
	}

	private List<TileMatch.MatchedDrop> reserveProofs(List<EventTile> tiles, String sourceName, List<LootDrop> matched)
	{
		List<TileMatch.MatchedDrop> targets = new ArrayList<>();
		// Reserving one drop changes which tile the next drop matches.
		for (LootDrop drop : matched)
		{
			TileMatch.MatchedDrop target = TileMatch.firstMatch(tiles, sourceName, drop.itemId);
			if (target == null)
			{
				continue;
			}
			EventBoardClient.reserve(target.item);
			target.itemName = drop.label;
			targets.add(target);
		}
		return targets;
	}

	private static List<TileMatch.MatchedDrop> dropsOf(List<LootDrop> matched)
	{
		List<TileMatch.MatchedDrop> targets = new ArrayList<>(matched.size());
		for (LootDrop drop : matched)
		{
			targets.add(drop.target);
		}
		return targets;
	}

	private ProofCapture.DiscordNotice discordNotice()
	{
		if (!config.submitProofs())
		{
			return null;
		}
		String webhook = DiscordWebhook.allowed(boardClient.discordWebhookUrl());
		if (webhook.isEmpty())
		{
			return null;
		}
		String player = localPlayerName();
		return new ProofCapture.DiscordNotice(webhook, player, boardClient.teamName());
	}

	private String localPlayerName()
	{
		if (client.getLocalPlayer() == null)
		{
			return null;
		}
		return client.getLocalPlayer().getName();
	}

	private String lootSource(String lootName)
	{
		String chat = raidChatName;
		if (chat != null && !RaidLoot.chatNameIsRecent(raidChatAt))
		{
			chat = null;
		}
		String source = RaidLoot.resolve(lootName, chat);
		if (RaidLoot.isChest(lootName))
		{
			raidChatName = null;
		}
		return source;
	}

	private Integer completionCount(String sourceName)
	{
		if (sourceName == null)
		{
			return null;
		}
		CompletionSeen seen = completionCounts.get(sourceName.toLowerCase(Locale.ROOT));
		if (seen == null)
		{
			String chatName = CompletionCount.chatNameForLoot(sourceName);
			if (chatName != null && !chatName.equalsIgnoreCase(sourceName))
			{
				seen = completionCounts.get(chatName.toLowerCase(Locale.ROOT));
			}
		}
		if (seen == null || !CompletionCount.isRecent(seen.at))
		{
			return null;
		}
		return seen.count;
	}

	private static final class LootMatch
	{
		final List<String> labels;
		final List<LootDrop> drops;

		LootMatch(List<String> labels, List<LootDrop> drops)
		{
			this.labels = labels;
			this.drops = drops;
		}
	}

	private static final class LootDrop
	{
		final int itemId;
		final String label;
		final TileMatch.MatchedDrop target;

		LootDrop(int itemId, String label, TileMatch.MatchedDrop target)
		{
			this.itemId = itemId;
			this.label = label;
			this.target = target;
		}
	}

	private static final class CompletionSeen
	{
		final int count;
		final long at;

		CompletionSeen(int count, long at)
		{
			this.count = count;
			this.at = at;
		}
	}
}
