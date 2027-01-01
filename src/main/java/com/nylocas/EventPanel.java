package com.nylocas;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JToolTip;
import javax.swing.ScrollPaneConstants;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;
import javax.swing.plaf.basic.BasicComboPopup;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.util.AsyncBufferedImage;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.LinkBrowser;
import net.runelite.client.util.SwingUtil;

final class EventPanel extends PluginPanel
{
	private static final int TEXT_WIDTH = 190;
	private static final int GRID_GAP = 2;
	private static final Border INCOMPLETE_BORDER = BorderFactory.createLineBorder(PanelColors.BOARD_TILE_INCOMPLETE_BORDER, 1);
	private static final Border COMPLETE_BORDER = BorderFactory.createLineBorder(PanelColors.BOARD_TILE_COMPLETE_BORDER, 1);
	private static final Border PARTIAL_BORDER = BorderFactory.createLineBorder(PanelColors.BOARD_TILE_PARTIAL_BORDER, 1);
	private static final Border SELECTED_BORDER = BorderFactory.createLineBorder(PanelColors.BOARD_TILE_SELECTED_BORDER, 1);
	private static final Border ITEM_BORDER = BorderFactory.createCompoundBorder(
		BorderFactory.createLineBorder(PanelColors.TILE_ITEM_CARD_BORDER, 1),
		new EmptyBorder(4, 4, 4, 6)
	);
	private static final int COOLDOWN_MS = 60_000;
	private static final int LINK_ICON = 16;
	private static final String ICON_STYLE = "border: 3,0,3,0,#0000";
	private static final String KEY_HINT = "Set key in config";
	static final String CONNECT_HINT = "Enable 'Connect to nylocas.com'";
	static final String CONNECT_FAILED = "Could not connect";
	private static final String CONNECTING = "Connecting...";
	private static final String INVALID_KEY = "Invalid key";

	private final NylocasPlugin plugin;
	private final JButton sessionButton = new JButton("Connect");
	private final JButton reconnectButton = new JButton("Reconnect");
	private final JPanel sessionButtons = new JPanel(new GridLayout(1, 1));
	private final JPanel countdown = new JPanel();
	private final JLabel countdownText = centeredLabel("", false, PanelColors.COUNTDOWN_LABEL);
	private Timer countdownTimer;
	private final JComboBox<TeamChoice> teamSelect = new JComboBox<>();
	private final JPanel teamHeader = new ShrinkWidth(new BorderLayout());
	private boolean fillingTeams;
	private long viewedTeamId;
	private int ownOpenRow;
	private final JLabel notice = new JLabel();
	private final JPanel noticePanel = new JPanel(new GridBagLayout());
	private boolean noticeShown;
	private String noticeMessage = "";
	private boolean hintShown;
	private final JLabel points = new TipLabel();
	private final JLabel rank = new JLabel();
	private final JPanel place = new JPanel(new BorderLayout(8, 0));
	private final JPanel statusRow = new ShrinkWidth(new BorderLayout(8, 4));
	private Double maxPoints;
	private final JPanel gridHost = new JPanel();
	private final JPanel detail = new JPanel();
	private final Map<JPanel, EventTile> cells = new HashMap<>();
	private final List<EventTile> knownTiles = new ArrayList<>();
	private int boardRows;
	private int boardCols;
	private boolean boardConcealed;
	private Instant boardRevealAt;
	private JLabel revealTime;
	private Timer revealTimer;
	private int openRow;
	private int rowTicket;
	private boolean refreshingRow;
	private Map<Integer, String> itemNames = Map.of();
	private Map<Integer, AsyncBufferedImage> itemImages = Map.of();
	private Map<Long, TileImages.Image> tileImages = Map.of();
	private JPanel selectedCell;
	private BufferedImage lockedIcon;
	private boolean fetching;
	private boolean refreshingBoard;
	private boolean connected;
	private Announce announce = Announce.NONE;
	private volatile boolean acceptBoard;
	private volatile boolean stopped;
	private long cooldownUntil;
	private Timer cooldownTimer;
	private String websiteUrl = NylocasUrls.event("", 0);

	EventPanel(NylocasPlugin plugin)
	{
		super();
		this.plugin = plugin;
		setBackground(PanelColors.BACKGROUND_COLOR);
		setBorder(new EmptyBorder(0, 0, PluginPanel.BORDER_OFFSET, 0));
		getScrollPane().setBackground(PanelColors.BACKGROUND_COLOR);
		getScrollPane().getViewport().setBackground(PanelColors.BACKGROUND_COLOR);
		if (getScrollPane().getViewport().getView() instanceof JComponent)
		{
			((JComponent) getScrollPane().getViewport().getView()).setBackground(PanelColors.BACKGROUND_COLOR);
		}
		getScrollPane().setBorder(BorderFactory.createMatteBorder(0, 1, 0, 1, PanelColors.BORDER_COLOR));
		getScrollPane().setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);

		String titleColor = hex(PanelColors.HEADER_ROW_TITLE);
		JLabel title = new JLabel("<html><b><span style='color: " + titleColor + "'>Nylocas Clan Events</span></b></html>");
		title.setForeground(PanelColors.HEADER_ROW_TITLE);

		JPanel titleWrap = new JPanel(new BorderLayout());
		titleWrap.setOpaque(false);
		titleWrap.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 0, 0, 1, PanelColors.HEADER_ROW_BORDER),
			new EmptyBorder(4, PluginPanel.BORDER_OFFSET, 4, 8)
		));
		titleWrap.add(title, BorderLayout.CENTER);

		JPanel buttons = new ShrinkWidth(new GridLayout(1, 3));
		buttons.setOpaque(false);
		buttons.setBorder(new EmptyBorder(4, 0, 4, 0));
		buttons.add(linkCell("website.png", "Website", () -> websiteUrl));
		buttons.add(linkCell("discord.png", "Discord", () -> NylocasUrls.DISCORD));
		buttons.add(linkCell("github.png", "GitHub", () -> NylocasUrls.GITHUB));

		JPanel titleRow = new JPanel(new BorderLayout());
		titleRow.setBackground(PanelColors.HEADER_ROW_BACKGROUND);
		titleRow.setBorder(BorderFactory.createMatteBorder(1, 1, 1, 1, PanelColors.HEADER_ROW_BORDER));
		titleRow.add(titleWrap, BorderLayout.WEST);
		titleRow.add(buttons, BorderLayout.CENTER);

		styleTeamSelect();
		teamSelect.addActionListener(event -> selectViewedTeam());
		teamSelect.setVisible(false);
		teamHeader.setOpaque(false);
		teamHeader.add(teamSelect, BorderLayout.CENTER);
		points.setForeground(PanelColors.TEAM_POINTS);
		points.setHorizontalAlignment(JLabel.RIGHT);
		points.setToolTipText("Team points / Maximum points");
		points.setVisible(false);
		rank.setForeground(PanelColors.TEXT_COLOR);
		rank.setHorizontalAlignment(JLabel.LEFT);
		rank.setVisible(false);
		place.setOpaque(false);
		place.add(rank, BorderLayout.WEST);
		place.add(points, BorderLayout.EAST);
		place.setVisible(false);
		statusRow.setBackground(PanelColors.BACKGROUND_COLOR);
		statusRow.setBorder(new EmptyBorder(8, PluginPanel.BORDER_OFFSET, 0, PluginPanel.BORDER_OFFSET));
		statusRow.add(teamHeader, BorderLayout.NORTH);
		statusRow.add(place, BorderLayout.SOUTH);
		add(statusRow);

		gridHost.setLayout(new BoxLayout(gridHost, BoxLayout.Y_AXIS));
		gridHost.setBackground(PanelColors.BACKGROUND_COLOR);
		gridHost.setBorder(new EmptyBorder(5, PluginPanel.BORDER_OFFSET, 0, PluginPanel.BORDER_OFFSET));
		gridHost.addComponentListener(new ComponentAdapter()
		{
			@Override
			public void componentResized(ComponentEvent event)
			{
				fitBoard();
			}
		});
		add(gridHost);

		detail.setLayout(new BoxLayout(detail, BoxLayout.Y_AXIS));
		detail.setBackground(PanelColors.BACKGROUND_COLOR);
		detail.setBorder(new EmptyBorder(8, PluginPanel.BORDER_OFFSET, 0, PluginPanel.BORDER_OFFSET));
		detail.addComponentListener(new ComponentAdapter()
		{
			@Override
			public void componentResized(ComponentEvent event)
			{
				if (hintShown)
				{
					fitHint();
				}
			}
		});
		add(detail);

		notice.setForeground(PanelColors.TEXT_COLOR);
		notice.setHorizontalAlignment(JLabel.CENTER);
		noticePanel.setOpaque(false);
		noticePanel.setVisible(false);
		noticePanel.setPreferredSize(new Dimension(0, 0));
		GridBagConstraints noticeConstraints = new GridBagConstraints();
		noticeConstraints.anchor = GridBagConstraints.CENTER;
		noticePanel.add(notice, noticeConstraints);
		add(noticePanel);
		getScrollPane().getViewport().addComponentListener(new ComponentAdapter()
		{
			@Override
			public void componentResized(ComponentEvent event)
			{
				if (noticeShown)
				{
					fitNotice();
				}
				if (hintShown)
				{
					fitHint();
				}
			}
		});

		styleSessionButton(sessionButton);
		sessionButton.addActionListener(event -> session());
		styleSessionButton(reconnectButton);
		reconnectButton.addActionListener(event -> reconnect());
		sessionButtons.setOpaque(false);
		sessionButtons.add(sessionButton);
		countdown.setLayout(new BoxLayout(countdown, BoxLayout.Y_AXIS));
		countdown.setOpaque(false);
		countdown.setBorder(new EmptyBorder(0, 0, 8, 0));
		countdown.setVisible(false);
		countdown.add(countdownText);
		JPanel sessionRow = new JPanel(new BorderLayout());
		sessionRow.setBackground(PanelColors.SESSION_ROW_BACKGROUND);
		sessionRow.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(1, 1, 1, 1, PanelColors.SESSION_ROW_BORDER),
			new EmptyBorder(8, PluginPanel.BORDER_OFFSET, 8, PluginPanel.BORDER_OFFSET)
		));
		sessionRow.add(countdown, BorderLayout.NORTH);
		sessionRow.add(sessionButtons, BorderLayout.CENTER);
		JPanel wrapped = getWrappedPanel();
		wrapped.setBackground(PanelColors.BACKGROUND_COLOR);
		wrapped.add(titleRow, BorderLayout.NORTH);
		wrapped.add(sessionRow, BorderLayout.SOUTH);

		onPluginKeyChanged();
	}

	@Override
	public JToolTip createToolTip()
	{
		return panelToolTip(this);
	}

	private static JToolTip panelToolTip(JComponent owner)
	{
		JToolTip tip = new JToolTip()
		{
			@Override
			public void updateUI()
			{
				super.updateUI();
				setOpaque(true);
				setBackground(PanelColors.BACKGROUND_COLOR);
			}
		};
		tip.setComponent(owner);
		return tip;
	}

	void onPluginKeyChanged()
	{
		if (stopped)
		{
			return;
		}
		if (connected || fetching || !cells.isEmpty())
		{
			disconnect();
			return;
		}
		refreshSetupHint();
		updateSessionButton();
	}

	void onWebsocketChanged()
	{
		if (stopped)
		{
			return;
		}
		updateSessionButton();
	}

	private JPanel linkCell(String resource, String tooltip, Supplier<String> url)
	{
		JPanel cell = new JPanel(new GridBagLayout());
		cell.setOpaque(false);
		cell.add(linkButton(resource, tooltip, url));
		return cell;
	}

	private JButton linkButton(String resource, String tooltip, Supplier<String> url)
	{
		BufferedImage image = ImageUtil.resizeImage(ImageUtil.loadImageResource(getClass(), resource), LINK_ICON, LINK_ICON);
		JButton button = new TipButton(new ImageIcon(image));
		button.setToolTipText(tooltip);
		button.setFocusable(false);
		button.setOpaque(false);
		button.setContentAreaFilled(false);
		button.setHorizontalAlignment(JButton.CENTER);
		button.setVerticalAlignment(JButton.CENTER);
		button.setMargin(new Insets(0, 0, 0, 0));
		SwingUtil.removeButtonDecorations(button);
		button.putClientProperty("FlatLaf.style", ICON_STYLE);
		button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		button.addActionListener(event -> LinkBrowser.browse(url.get()));
		return button;
	}

	private String currentKey()
	{
		return plugin.pluginKey();
	}

	private void refreshSetupHint()
	{
		String hint = setupHint();
		if (!hint.isEmpty())
		{
			if (!noticeShown || setupHintShown())
			{
				showMessage(hint);
			}
			return;
		}
		if (noticeShown && setupHintShown())
		{
			showMessage(" ");
		}
	}

	private String setupHint()
	{
		return setupHint(plugin.connectAllowed(), currentKey());
	}

	static String setupHint(boolean connectAllowed, String key)
	{
		boolean keyMissing = key == null || key.isEmpty();
		if (!connectAllowed && keyMissing)
		{
			return CONNECT_HINT + "\n\n" + KEY_HINT;
		}
		if (!connectAllowed)
		{
			return CONNECT_HINT;
		}
		if (keyMissing)
		{
			return KEY_HINT;
		}
		return "";
	}

	private boolean setupHintShown()
	{
		return KEY_HINT.equals(noticeMessage)
			|| CONNECT_HINT.equals(noticeMessage)
			|| (CONNECT_HINT + "\n\n" + KEY_HINT).equals(noticeMessage);
	}

	void connectOnLogin()
	{
		if (stopped || fetching || plugin.atLoginScreen())
		{
			return;
		}
		String key = currentKey();
		if (key.isEmpty() || !plugin.connectAllowed())
		{
			return;
		}
		if (connected)
		{
			plugin.endSession();
			connected = false;
		}
		announce = Announce.OPEN;
		fetching = true;
		refreshingBoard = false;
		acceptBoard = true;
		updateSessionButton();
		showMessage(CONNECTING);
		clearRank();
		clearPoints();
		clearBoard();
		if (!plugin.fetchEvent(key, this))
		{
			announce = Announce.NONE;
			fetching = false;
			updateSessionButton();
			return;
		}
		startCooldown();
	}

	private void session()
	{
		announce = Announce.NONE;
		if (plugin.atLoginScreen() && !connected)
		{
			return;
		}
		if (connected)
		{
			disconnect();
			return;
		}
		String key = currentKey();
		if (key.isEmpty() || fetching || coolingDown() || !plugin.connectAllowed())
		{
			return;
		}
		fetching = true;
		refreshingBoard = false;
		acceptBoard = true;
		updateSessionButton();
		showMessage(CONNECTING);
		clearRank();
		clearPoints();
		clearBoard();
		if (!plugin.fetchEvent(key, this))
		{
			fetching = false;
			refreshingBoard = false;
			updateSessionButton();
			return;
		}
		announce = Announce.OPEN;
		startCooldown();
	}

	private void reconnect()
	{
		if (plugin.atLoginScreen() || !connected || fetching || coolingDown())
		{
			return;
		}
		String key = currentKey();
		if (key.isEmpty() || !plugin.connectAllowed())
		{
			return;
		}
		announce = Announce.RECONNECT;
		fetching = true;
		refreshingBoard = true;
		acceptBoard = true;
		updateSessionButton();
		showMessage(CONNECTING);
		if (!plugin.fetchEvent(key, this))
		{
			announce = Announce.NONE;
			fetching = false;
			refreshingBoard = false;
			updateSessionButton();
			return;
		}
		startCooldown();
	}

	void refetchAfterDrop()
	{
		if (stopped || !connected)
		{
			return;
		}
		if (fetching)
		{
			plugin.socketRefetchFailed();
			return;
		}
		String key = currentKey();
		if (key.isEmpty())
		{
			return;
		}
		announce = Announce.NONE;
		fetching = true;
		refreshingBoard = true;
		acceptBoard = true;
		updateSessionButton();
		if (!plugin.fetchAfterDrop(key, this))
		{
			fetching = false;
			refreshingBoard = false;
			updateSessionButton();
			plugin.socketRefetchFailed();
		}
	}

	void dropRefetchFailed()
	{
		if (stopped)
		{
			return;
		}
		fetching = false;
		refreshingBoard = false;
		updateSessionButton();
		plugin.socketRefetchFailed();
	}

	void refetchMissingTile()
	{
		if (stopped || !connected)
		{
			return;
		}
		plugin.refreshEvent((int) (System.currentTimeMillis() / 1000L), rowTicket);
	}

	void loggedOut()
	{
		if (stopped)
		{
			return;
		}
		if (!connected && !fetching && cells.isEmpty())
		{
			updateSessionButton();
			return;
		}
		disconnect();
	}

	private void disconnect()
	{
		connected = false;
		fetching = false;
		refreshingBoard = false;
		acceptBoard = false;
		announce = Announce.NONE;
		plugin.endSession();
		clearRank();
		clearPoints();
		clearBoard();
		viewedTeamId = 0;
		ownOpenRow = 0;
		hideTeamSelect();
		showMessage(setupHint());
		updateSessionButton();
	}

	void stop()
	{
		stopped = true;
		connected = false;
		refreshingBoard = false;
		acceptBoard = false;
		if (cooldownTimer != null)
		{
			cooldownTimer.stop();
		}
		stopRevealTimer();
		stopCountdownTimer();
	}

	private void startCooldown()
	{
		cooldownUntil = System.currentTimeMillis() + COOLDOWN_MS;
		if (cooldownTimer != null)
		{
			cooldownTimer.stop();
		}
		cooldownTimer = new Timer(1_000, event -> updateCooldown());
		cooldownTimer.setRepeats(true);
		cooldownTimer.start();
		updateSessionButton();
	}

	private void updateCooldown()
	{
		if (!coolingDown())
		{
			cooldownUntil = 0;
			if (cooldownTimer != null)
			{
				cooldownTimer.stop();
			}
			updateSessionButton();
			return;
		}
		updateSessionButton();
		long remaining = cooldownUntil - System.currentTimeMillis();
		if (remaining < 1_000 && cooldownTimer != null)
		{
			cooldownTimer.setDelay((int) Math.max(1, remaining));
		}
	}

	private boolean coolingDown()
	{
		return System.currentTimeMillis() < cooldownUntil;
	}

	static String cooldownLabel(long remainingMs)
	{
		long seconds = Math.max(0, (remainingMs + 999) / 1_000);
		return seconds + "s";
	}

	void notOnTeam()
	{
		if (stopped)
		{
			return;
		}
		disconnect();
		showMessage("You are not authorized \nto access this event");
	}

	static String fetchStatus(String error)
	{
		if ("unauthorized".equals(error) || "not found".equals(error))
		{
			return INVALID_KEY;
		}
		return error;
	}

	void showStatus(String message)
	{
		if (stopped)
		{
			return;
		}
		fetching = false;
		announce = Announce.NONE;
		boolean ended = "event has ended".equals(message);
		message = fetchStatus(message);
		refreshingBoard = false;
		connected = false;
		acceptBoard = false;
		clearRank();
		clearPoints();
		clearBoard();
		viewedTeamId = 0;
		ownOpenRow = 0;
		hideTeamSelect();
		if (ended)
		{
			plugin.announceEventEnded();
			plugin.clearPluginKey();
			showMessage(setupHint());
			updateSessionButton();
			return;
		}
		showMessage(message);
		updateSessionButton();
	}

	private void showMessage(String message)
	{
		if (message == null || message.isBlank())
		{
			clearNotice();
			return;
		}
		showNotice(message);
	}

	private void showNotice(String message)
	{
		noticeShown = true;
		noticeMessage = message;
		notice.setText("<html><body style='text-align: center; width: " + TEXT_WIDTH + "px'>" + escape(message).replace("\n", "<br>") + "</body></html>");
		hideTeamSelect();
		statusRow.setPreferredSize(new Dimension(0, 0));
		gridHost.setPreferredSize(new Dimension(0, 0));
		detail.setPreferredSize(new Dimension(0, 0));
		noticePanel.setVisible(true);
		fitNotice();
		revalidate();
		repaint();
	}

	private void clearNotice()
	{
		if (!noticeShown)
		{
			return;
		}
		noticeShown = false;
		noticeMessage = "";
		noticePanel.setVisible(false);
		noticePanel.setPreferredSize(new Dimension(0, 0));
		statusRow.setPreferredSize(null);
		gridHost.setPreferredSize(null);
		detail.setPreferredSize(null);
		revalidate();
		repaint();
	}

	private void fitNotice()
	{
		int view = getScrollPane().getViewport().getHeight();
		Insets insets = getInsets();
		int vgap = getLayout() instanceof GridLayout ? ((GridLayout) getLayout()).getVgap() : 0;
		int gaps = Math.max(0, getComponentCount() - 1) * vgap;
		int inner = Math.max(1, view - insets.top - insets.bottom - gaps);
		Dimension next = new Dimension(PluginPanel.PANEL_WIDTH, inner);
		if (next.equals(noticePanel.getPreferredSize()))
		{
			return;
		}
		noticePanel.setPreferredSize(next);
		revalidate();
	}

	void reloadHiddenBoard()
	{
		if (stopped || !connected)
		{
			return;
		}
		plugin.refreshEvent((int) (System.currentTimeMillis() / 1000L), rowTicket);
	}

	void reloadStartBoard()
	{
		if (stopped || !connected)
		{
			return;
		}
		plugin.refreshEventAtStart((int) (System.currentTimeMillis() / 1000L), rowTicket);
	}

	void showBoard(EventBoard board, Map<Integer, String> names, Map<Integer, AsyncBufferedImage> images, Map<Long, TileImages.Image> tileImages, boolean reopenSocket, int rowTicket)
	{
		if (stopped || !acceptBoard || (!reopenSocket && rowTicket != this.rowTicket))
		{
			return;
		}
		fetching = false;
		refreshingBoard = false;
		clearNotice();
		websiteUrl = NylocasUrls.event(board == null ? "" : board.type, board == null ? 0 : board.eventId);
		connected = true;
		refreshingRow = false;
		ownOpenRow = board == null ? 0 : board.openRow;
		fillTeamSelect(board);
		showViewedTeam(board);
		itemNames = names == null ? Map.of() : names;
		itemImages = images == null ? Map.of() : images;
		this.tileImages = tileImages == null ? Map.of() : tileImages;
		knownTiles.clear();
		if (board != null && board.boardHidden)
		{
			boardRows = board.rows;
			boardCols = board.cols;
			openRow = viewedOpenRow(board);
			boardConcealed = true;
			boardRevealAt = EventTime.parse(board.boardVisibleAt);
			selectedCell = null;
			paintGrid();
			showViewedTeam(board);
			updateSessionButton();
			if (reopenSocket)
			{
				plugin.openWebsocket(board);
				plugin.noteSession(board);
				if (announce != Announce.NONE)
				{
					boolean reconnected = announce == Announce.RECONNECT;
					announce = Announce.NONE;
					plugin.announceSession(board, reconnected);
				}
			}
			plugin.scheduleBoardReveal(board);
			plugin.scheduleStartRefresh(board);
			syncCountdown();
			return;
		}
		boardConcealed = false;
		boardRevealAt = null;
		stopRevealTimer();
		plugin.scheduleBoardReveal(null);
		plugin.scheduleStartRefresh(board);
		fillKnownTiles(viewedTeamId);
		boardRows = board == null ? 0 : board.rows;
		boardCols = board == null ? 0 : board.cols;
		openRow = viewedOpenRow(board);
		selectedCell = null;
		paintGrid();
		updateSessionButton();
		syncCountdown();
		if (reopenSocket)
		{
			plugin.openWebsocket(board);
			plugin.noteSession(board);
			if (announce != Announce.NONE)
			{
				boolean reconnected = announce == Announce.RECONNECT;
				announce = Announce.NONE;
				plugin.announceSession(board, reconnected);
			}
		}
	}

	void rowRefreshFailed()
	{
		refreshingRow = false;
	}

	void noteOpenRow(int next)
	{
		if (stopped || !connected || next == openRow)
		{
			return;
		}
		if (next > openRow)
		{
			rowTicket++;
			refreshingRow = false;
			openRow = next;
			fillKnownTiles(viewedTeamId);
			long selectedId = selectedTileId();
			paintGrid();
			reselect(selectedId);
			return;
		}
		if (refreshingRow)
		{
			return;
		}
		refreshingRow = true;
		plugin.refreshEvent(next, rowTicket);
	}

	void noteOwnOpenRow(int next)
	{
		if (stopped || !connected || next == ownOpenRow)
		{
			return;
		}
		if (next > ownOpenRow)
		{
			ownOpenRow = next;
			return;
		}
		if (refreshingRow)
		{
			return;
		}
		refreshingRow = true;
		plugin.refreshEvent(next, rowTicket);
	}

	long viewedTeamId()
	{
		return viewedTeamId;
	}

	private void paintGrid()
	{
		selectedCell = null;
		cells.clear();
		gridHost.removeAll();
		detail.removeAll();
		BoardGrid grid = new BoardGrid(boardRows, boardCols);
		grid.fit(boardWidth());
		for (int row = 0; row < boardRows; row++)
		{
			for (int col = 0; col < boardCols; col++)
			{
				EventTile tile = tileAt(knownTiles, row, col);
				if (boardConcealed && row >= openRow)
				{
					grid.add(questionCell());
					continue;
				}
				if (row < openRow || tile == null)
				{
					grid.add(lockedCell(tile == null && row >= openRow));
					continue;
				}
				grid.add(tileCell(tile));
			}
		}
		gridHost.add(grid);
		showBoardHint();
		gridHost.revalidate();
		gridHost.repaint();
		detail.revalidate();
		detail.repaint();
		revalidate();
		repaint();
	}

	private long selectedTileId()
	{
		if (selectedCell == null)
		{
			return -1;
		}
		EventTile tile = cells.get(selectedCell);
		return tile == null ? -1 : tile.id;
	}

	private void reselect(long tileId)
	{
		if (tileId < 0)
		{
			return;
		}
		for (Map.Entry<JPanel, EventTile> entry : cells.entrySet())
		{
			EventTile tile = entry.getValue();
			if (tile != null && tile.id == tileId)
			{
				select(entry.getKey());
				return;
			}
		}
	}

	private int boardWidth()
	{
		int inner = gridHost.getWidth() - gridHost.getInsets().left - gridHost.getInsets().right;
		if (gridHost.getWidth() > 0)
		{
			return Math.max(1, inner);
		}
		int bar = getScrollPane().getVerticalScrollBar().getPreferredSize().width;
		if (bar <= 0)
		{
			bar = PluginPanel.SCROLLBAR_WIDTH;
		}
		Insets scroll = getScrollPane().getInsets();
		Insets panel = getInsets();
		Insets host = gridHost.getInsets();
		int view = PluginPanel.PANEL_WIDTH + PluginPanel.SCROLLBAR_WIDTH - scroll.left - scroll.right - bar;
		return Math.max(1, view - panel.left - panel.right - host.left - host.right);
	}

	private void fitBoard()
	{
		if (gridHost.getComponentCount() != 1 || !(gridHost.getComponent(0) instanceof BoardGrid))
		{
			return;
		}
		int width = gridHost.getWidth() - gridHost.getInsets().left - gridHost.getInsets().right;
		if (width <= 0)
		{
			return;
		}
		BoardGrid grid = (BoardGrid) gridHost.getComponent(0);
		if (grid.getPreferredSize().width == width)
		{
			return;
		}
		Dimension before = grid.getPreferredSize();
		grid.fit(width);
		if (grid.getPreferredSize().equals(before))
		{
			return;
		}
		gridHost.revalidate();
	}

	private JPanel tileCell(EventTile tile)
	{
		JPanel cell = new TipPanel(new GridLayout(1, 1));
		cell.setBackground(tileColor(tile));
		cell.setBorder(tileBorder(tile));
		cell.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		String tip = tileTooltip(tile);
		cell.setToolTipText(tip);
		TileView view = new TileView();
		view.show(tileImages.get(tile.id));
		view.setToolTipText(tip);
		cell.add(view);
		cells.put(cell, tile);
		MouseAdapter select = new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent event)
			{
				select(cell);
			}
		};
		cell.addMouseListener(select);
		view.addMouseListener(select);
		return cell;
	}

	private void showBoardHint()
	{
		hintShown = true;
		revealTime = null;
		stopRevealTimer();
		detail.removeAll();
		detail.setLayout(new GridBagLayout());
		JPanel body = new JPanel();
		body.setOpaque(false);
		body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
		if (boardConcealed)
		{
			body.add(centeredLabel("Board revealed in", true, PanelColors.BOARD_REVEALED_IN));
			revealTime = centeredLabel(boardRevealCountdown(boardRevealAt, Instant.now()), false, PanelColors.BOARD_COUNTDOWN);
			body.add(revealTime);
			startRevealTimer();
		}
		else
		{
			body.add(centeredLabel("Select a tile", true, PanelColors.BOARD_SELECT_TILE));
		}
		GridBagConstraints constraints = new GridBagConstraints();
		constraints.anchor = GridBagConstraints.CENTER;
		detail.add(body, constraints);
		fitHint();
	}

	private void showTileDetails()
	{
		hintShown = false;
		detail.setPreferredSize(null);
		detail.setLayout(new BoxLayout(detail, BoxLayout.Y_AXIS));
	}

	private void fitHint()
	{
		if (!hintShown || noticeShown)
		{
			return;
		}
		int view = getScrollPane().getViewport().getHeight();
		if (view <= 0)
		{
			return;
		}
		int top = detail.getY();
		if (top <= 0)
		{
			int vgap = getLayout() instanceof GridLayout ? ((GridLayout) getLayout()).getVgap() : 0;
			top = getInsets().top + statusRow.getPreferredSize().height + gridHost.getPreferredSize().height + vgap * 2;
		}
		int content = detail.getInsets().top + detail.getInsets().bottom;
		for (Component child : detail.getComponents())
		{
			content += child.getPreferredSize().height;
		}
		int remaining = view - top - heightAfter(detail) - getInsets().bottom;
		int inner = Math.max(content, remaining);
		Dimension next = new Dimension(PluginPanel.PANEL_WIDTH, inner);
		if (next.equals(detail.getPreferredSize()))
		{
			return;
		}
		detail.setPreferredSize(next);
		revalidate();
	}

	private int heightAfter(Component start)
	{
		int extra = 0;
		boolean seen = false;
		int vgap = getLayout() instanceof GridLayout ? ((GridLayout) getLayout()).getVgap() : 0;
		for (Component child : getComponents())
		{
			if (seen)
			{
				extra += vgap + child.getPreferredSize().height;
			}
			if (child == start)
			{
				seen = true;
			}
		}
		return extra;
	}

	private void startRevealTimer()
	{
		if (revealTimer != null)
		{
			revealTimer.stop();
		}
		revealTimer = new Timer(1_000, event -> updateRevealCountdown());
		revealTimer.start();
	}

	private void stopRevealTimer()
	{
		if (revealTimer != null)
		{
			revealTimer.stop();
		}
	}

	private void updateRevealCountdown()
	{
		if (stopped || !boardConcealed || revealTime == null)
		{
			stopRevealTimer();
			return;
		}
		revealTime.setText(centeredHtml(boardRevealCountdown(boardRevealAt, Instant.now()), false, PanelColors.BOARD_COUNTDOWN));
	}

	static String boardRevealCountdown(Instant visibleAt, Instant now)
	{
		if (visibleAt == null || now == null)
		{
			return "";
		}
		long seconds = Math.max(0, Duration.between(now, visibleAt).getSeconds());
		return EventOverlay.countdown(seconds);
	}

	static boolean showStartCountdown(boolean connected, Instant startsAt, Instant now)
	{
		return connected && EventTime.beforeStart(startsAt, now);
	}

	static boolean showEndCountdown(boolean connected, Instant startsAt, Instant endsAt, Instant now)
	{
		return connected && now != null && endsAt != null && !EventTime.beforeStart(startsAt, now) && !EventTime.afterEnd(endsAt, now);
	}

	static String sessionCountdownHeading(boolean connected, Instant startsAt, Instant endsAt, Instant now)
	{
		if (showStartCountdown(connected, startsAt, now))
		{
			return "Starts in:";
		}
		if (showEndCountdown(connected, startsAt, endsAt, now))
		{
			return "Ends in:";
		}
		return "";
	}

	static Instant sessionCountdownTarget(boolean connected, Instant startsAt, Instant endsAt, Instant now)
	{
		if (showStartCountdown(connected, startsAt, now))
		{
			return startsAt;
		}
		if (showEndCountdown(connected, startsAt, endsAt, now))
		{
			return endsAt;
		}
		return null;
	}

	static String eventStartCountdown(Instant startsAt, Instant now)
	{
		return eventCountdown(startsAt, now);
	}

	static String eventEndCountdown(Instant endsAt, Instant now)
	{
		return eventCountdown(endsAt, now);
	}

	static String eventCountdown(Instant target, Instant now)
	{
		if (target == null || now == null)
		{
			return "";
		}
		long seconds = Math.max(0, Duration.between(now, target).getSeconds());
		return EventOverlay.countdown(seconds);
	}

	static String sessionCountdownLine(boolean connected, Instant startsAt, Instant endsAt, Instant now)
	{
		String heading = sessionCountdownHeading(connected, startsAt, endsAt, now);
		if (heading.isEmpty())
		{
			return "";
		}
		return heading + " " + eventCountdown(sessionCountdownTarget(connected, startsAt, endsAt, now), now);
	}

	private void syncCountdown()
	{
		Instant now = Instant.now();
		if (stopped || sessionCountdownTarget(connected, plugin.eventStartsAt(), plugin.eventEndsAt(), now) == null)
		{
			hideCountdown();
			return;
		}
		countdown.setVisible(true);
		updateCountdownText();
		startCountdownTimer();
		countdown.revalidate();
		countdown.repaint();
		if (countdown.getParent() != null)
		{
			countdown.getParent().revalidate();
			countdown.getParent().repaint();
		}
	}

	private void hideCountdown()
	{
		stopCountdownTimer();
		if (!countdown.isVisible())
		{
			return;
		}
		countdown.setVisible(false);
		countdown.revalidate();
		countdown.repaint();
		if (countdown.getParent() != null)
		{
			countdown.getParent().revalidate();
			countdown.getParent().repaint();
		}
	}

	private void startCountdownTimer()
	{
		if (countdownTimer != null)
		{
			countdownTimer.stop();
		}
		countdownTimer = new Timer(1_000, event -> updateCountdown());
		countdownTimer.start();
	}

	private void stopCountdownTimer()
	{
		if (countdownTimer != null)
		{
			countdownTimer.stop();
		}
	}

	private void updateCountdown()
	{
		Instant now = Instant.now();
		if (stopped || sessionCountdownTarget(connected, plugin.eventStartsAt(), plugin.eventEndsAt(), now) == null)
		{
			hideCountdown();
			return;
		}
		updateCountdownText();
	}

	private void updateCountdownText()
	{
		Instant now = Instant.now();
		Instant startsAt = plugin.eventStartsAt();
		Instant endsAt = plugin.eventEndsAt();
		countdownText.setText(centeredHtml(sessionCountdownLine(connected, startsAt, endsAt, now), false, PanelColors.COUNTDOWN_LABEL));
	}

	private JPanel questionCell()
	{
		JPanel cell = new JPanel(new GridBagLayout());
		cell.setBackground(PanelColors.BOARD_TILE_INCOMPLETE_BACKGROUND);
		cell.setBorder(INCOMPLETE_BORDER);
		JLabel mark = new JLabel("?");
		mark.setFont(mark.getFont().deriveFont(Font.BOLD, 18f));
		mark.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		cell.add(mark);
		return cell;
	}

	private JPanel lockedCell(boolean empty)
	{
		JPanel cell = new TipPanel(new GridBagLayout());
		cell.setBackground(PanelColors.BOARD_TILE_INCOMPLETE_BACKGROUND);
		cell.setBorder(INCOMPLETE_BORDER);
		String tip = empty ? "Empty" : "Locked";
		cell.setToolTipText(tip);
		if (!empty)
		{
			JLabel icon = new TipLabel(new ImageIcon(lockedIcon()));
			icon.setToolTipText(tip);
			cell.add(icon);
		}
		return cell;
	}

	private BufferedImage lockedIcon()
	{
		if (lockedIcon == null)
		{
			lockedIcon = ImageUtil.loadImageResource(getClass(), "locked.png");
		}
		return lockedIcon;
	}

	private void select(JPanel cell)
	{
		if (selectedCell != null)
		{
			selectedCell.setBorder(tileBorder(cells.get(selectedCell)));
		}
		selectedCell = cell;
		cell.setBorder(SELECTED_BORDER);
		EventTile tile = cells.get(cell);
		showTileDetails();
		detail.removeAll();
		if (tile == null)
		{
			detail.revalidate();
			detail.repaint();
			return;
		}
		detail.add(titleRow(tile));
		detail.add(statusLine(tile));
		if (tile.items != null)
		{
			for (EventItem item : tile.items)
			{
				if (item == null)
				{
					continue;
				}
				detail.add(Box.createVerticalStrut(4));
				detail.add(itemCard(tile, item));
			}
		}
		detail.revalidate();
		detail.repaint();
		revalidate();
		repaint();
	}

	private void clearBoard()
	{
		websiteUrl = NylocasUrls.event("", 0);
		selectedCell = null;
		cells.clear();
		knownTiles.clear();
		boardRows = 0;
		boardCols = 0;
		boardConcealed = false;
		boardRevealAt = null;
		revealTime = null;
		hintShown = false;
		stopRevealTimer();
		hideCountdown();
		detail.setPreferredSize(null);
		detail.setLayout(new BoxLayout(detail, BoxLayout.Y_AXIS));
		openRow = 0;
		refreshingRow = false;
		itemNames = Map.of();
		itemImages = Map.of();
		tileImages = Map.of();
		gridHost.removeAll();
		detail.removeAll();
		gridHost.revalidate();
		gridHost.repaint();
		detail.revalidate();
		detail.repaint();
	}

	private void fillTeamSelect(EventBoard board)
	{
		fillingTeams = true;
		teamSelect.removeAllItems();
		List<EventTeam> teams = plugin.teams();
		if (teams.isEmpty() && board != null && board.teams != null)
		{
			teams = board.teams;
		}
		long own = plugin.ownTeamId();
		teams = selectorTeams(teams, own);
		boolean keep = false;
		TeamChoice selected = null;
		TeamChoice ownChoice = null;
		for (EventTeam team : teams)
		{
			if (team == null || team.name == null || team.name.isEmpty())
			{
				continue;
			}
			TeamChoice choice = new TeamChoice(team.id, team.name);
			teamSelect.addItem(choice);
			if (team.id == viewedTeamId)
			{
				keep = true;
				selected = choice;
			}
			if (team.id == own)
			{
				ownChoice = choice;
			}
		}
		if (!keep)
		{
			viewedTeamId = ownChoice == null ? 0 : ownChoice.id;
			selected = ownChoice;
		}
		if (selected != null)
		{
			teamSelect.setSelectedItem(selected);
		}
		fillingTeams = false;
		paintTeamSelect();
		teamSelect.setVisible(teamSelect.getItemCount() > 0);
	}

	private void selectViewedTeam()
	{
		if (fillingTeams || stopped || !connected)
		{
			return;
		}
		TeamChoice choice = (TeamChoice) teamSelect.getSelectedItem();
		if (choice == null || choice.id == viewedTeamId)
		{
			return;
		}
		viewedTeamId = choice.id;
		paintTeamSelect();
		showViewedTeam(null);
		if (boardConcealed)
		{
			openRow = viewedOpenRow(null);
			paintGrid();
			return;
		}
		long selectedId = selectedTileId();
		fillKnownTiles(viewedTeamId);
		openRow = viewedOpenRow(null);
		paintGrid();
		reselect(selectedId);
	}

	private void showViewedTeam(EventBoard board)
	{
		EventTeam team = plugin.team(viewedTeamId);
		if (team == null && board != null)
		{
			team = board.teamById(viewedTeamId);
		}
		if (team == null)
		{
			showRank(board);
			showPoints(board);
			return;
		}
		EventBoard view = new EventBoard();
		view.rank = team.rank;
		view.points = team.points;
		view.maxPoints = board == null ? maxPoints : board.maxPoints;
		view.teams = standingTeams(board);
		showRank(view);
		showPoints(view);
	}

	private void fillKnownTiles(long teamId)
	{
		knownTiles.clear();
		List<EventTile> tiles = plugin.viewTiles(teamId);
		if (tiles == null)
		{
			return;
		}
		for (EventTile tile : tiles)
		{
			if (tile != null)
			{
				knownTiles.add(tile);
			}
		}
	}

	private int viewedOpenRow(EventBoard board)
	{
		EventTeam team = plugin.team(viewedTeamId);
		if (team == null && board != null)
		{
			team = board.teamById(viewedTeamId);
		}
		if (team != null)
		{
			return team.openRow;
		}
		return board == null ? 0 : board.openRow;
	}

	private void hideTeamSelect()
	{
		fillingTeams = true;
		teamSelect.removeAllItems();
		fillingTeams = false;
		paintTeamSelect();
		teamSelect.setVisible(false);
	}

	private static void styleSessionButton(JButton button)
	{
		button.setFocusable(false);
		button.setBackground(PanelColors.SESSION_BUTTON_BACKGROUND);
		button.setForeground(PanelColors.SESSION_BUTTON_TEXT);
		button.putClientProperty("FlatLaf.style",
			"disabledBackground: " + hex(PanelColors.SESSION_BUTTON_DISABLED_BACKGROUND)
				+ "; disabledText: " + hex(PanelColors.SESSION_BUTTON_DISABLED_TEXT)
				+ "; borderColor: " + hex(PanelColors.SESSION_BUTTON_BORDER)
				+ "; disabledBorderColor: " + hex(PanelColors.SESSION_BUTTON_BORDER)
				+ "; focusedBorderColor: " + hex(PanelColors.SESSION_BUTTON_BORDER)
				+ "; hoverBorderColor: " + hex(PanelColors.SESSION_BUTTON_BORDER));
	}

	private void styleTeamSelect()
	{
		teamSelect.setFocusable(false);
		teamSelect.setBackground(PanelColors.TEAM_SELECTOR_BACKGROUND);
		teamSelect.setForeground(PanelColors.TEXT_COLOR);
		teamSelect.putClientProperty("FlatLaf.style",
			"background: " + hex(PanelColors.TEAM_SELECTOR_BACKGROUND)
				+ "; buttonBackground: " + hex(PanelColors.TEAM_SELECTOR_BACKGROUND)
				+ "; borderColor: " + hex(PanelColors.TEAM_SELECTOR_BORDER)
				+ "; focusedBorderColor: " + hex(PanelColors.TEAM_SELECTOR_BORDER));
		teamSelect.setFont(teamSelect.getFont().deriveFont(Font.BOLD));
		teamSelect.setRenderer(new TeamRenderer());
		teamSelect.putClientProperty("Popup.borderCornerRadius", 0);
		teamSelect.putClientProperty("Popup.dropShadowPainted", Boolean.FALSE);
		teamSelect.addPopupMenuListener(new PopupMenuListener()
		{
			@Override
			public void popupMenuWillBecomeVisible(PopupMenuEvent event)
			{
				styleTeamPopup();
			}

			@Override
			public void popupMenuWillBecomeInvisible(PopupMenuEvent event)
			{
			}

			@Override
			public void popupMenuCanceled(PopupMenuEvent event)
			{
			}
		});
	}

	private void styleTeamPopup()
	{
		if (teamSelect.getAccessibleContext() == null)
		{
			return;
		}
		Object child = teamSelect.getAccessibleContext().getAccessibleChild(0);
		if (!(child instanceof BasicComboPopup))
		{
			return;
		}
		BasicComboPopup popup = (BasicComboPopup) child;
		popup.setBorder(BorderFactory.createLineBorder(PanelColors.TEAM_SELECTOR_DROPDOWN_BORDER, 1));
		popup.setBackground(PanelColors.TEAM_SELECTOR_DROPDOWN_BACKGROUND);
		JList<?> list = popup.getList();
		list.setBackground(PanelColors.TEAM_SELECTOR_DROPDOWN_BACKGROUND);
		list.setSelectionBackground(PanelColors.TEAM_DROPDOWN_HOVER);
		list.setSelectionForeground(PanelColors.TEXT_COLOR);
		list.setBorder(null);
		if (list.getParent() != null)
		{
			list.getParent().setBackground(PanelColors.TEAM_SELECTOR_DROPDOWN_BACKGROUND);
			if (list.getParent().getParent() instanceof JComponent)
			{
				JComponent scroller = (JComponent) list.getParent().getParent();
				scroller.setBackground(PanelColors.TEAM_SELECTOR_DROPDOWN_BACKGROUND);
				scroller.setBorder(null);
			}
		}
		if (popup instanceof JPopupMenu)
		{
			popup.putClientProperty("Popup.borderCornerRadius", 0);
			popup.putClientProperty("Popup.dropShadowPainted", Boolean.FALSE);
		}
	}

	private void paintTeamSelect()
	{
		TeamChoice choice = (TeamChoice) teamSelect.getSelectedItem();
		boolean own = choice != null && plugin.isOwnTeam(choice.id, choice.name);
		teamSelect.setForeground(teamColor(own));
	}

	static Color teamColor(boolean own)
	{
		return own ? PanelColors.OWN_TEAM_NAME : PanelColors.ENEMY_TEAM_NAME;
	}

	static List<EventTeam> selectorTeams(List<EventTeam> teams, long ownTeamId)
	{
		if (teams == null || teams.isEmpty())
		{
			return List.of();
		}
		List<EventTeam> ordered = new ArrayList<>();
		EventTeam own = null;
		for (EventTeam team : teams)
		{
			if (team == null)
			{
				continue;
			}
			if (own == null && ownTeamId != 0 && team.id == ownTeamId)
			{
				own = team;
				continue;
			}
			ordered.add(team);
		}
		if (own != null)
		{
			ordered.add(0, own);
		}
		return ordered;
	}

	void refreshTeamMenu()
	{
		if (stopped)
		{
			return;
		}
		teamSelect.repaint();
		if (!teamSelect.isPopupVisible() || teamSelect.getAccessibleContext() == null)
		{
			return;
		}
		Object child = teamSelect.getAccessibleContext().getAccessibleChild(0);
		if (child instanceof BasicComboPopup)
		{
			((BasicComboPopup) child).getList().repaint();
		}
	}

	private static final class TeamChoice
	{
		private final long id;
		private final String name;

		private TeamChoice(long id, String name)
		{
			this.id = id;
			this.name = name;
		}

		@Override
		public String toString()
		{
			return name;
		}
	}

	private final class TeamRenderer implements ListCellRenderer<TeamChoice>
	{
		private final JLabel closed = new JLabel();
		private final JPanel row = new JPanel(new BorderLayout(6, 0));
		private final JLabel place = new JLabel();
		private final JLabel name = new JLabel();
		private final JLabel score = new JLabel();

		private TeamRenderer()
		{
			row.add(place, BorderLayout.WEST);
			row.add(name, BorderLayout.CENTER);
			row.add(score, BorderLayout.EAST);
			place.setOpaque(false);
			name.setOpaque(false);
			score.setOpaque(false);
			score.setHorizontalAlignment(JLabel.RIGHT);
		}

		@Override
		public Component getListCellRendererComponent(JList<? extends TeamChoice> list, TeamChoice choice, int index, boolean selected, boolean focused)
		{
			boolean own = choice != null && plugin.isOwnTeam(choice.id, choice.name);
			String teamName = choice == null || choice.name == null ? "" : choice.name;
			Font font = teamSelect.getFont();
			EventTeam team = choice == null ? null : plugin.team(choice.id);
			List<EventTeam> teams = standingTeams(null);
			String rankText = placeLabel(team == null ? null : team.rank, teams);
			String pointsText = pointsLabel(team == null ? null : team.points, maxPoints);
			int rankSlot = rankText.isEmpty() ? 0 : rankSlotWidth(teamSelect.getFontMetrics(font), teams);
			int rowWidth = dropdownRowWidth(teamSelect.getFontMetrics(font), rankSlot, teamName, pointsText);
			if (index < 0)
			{
				closed.setPreferredSize(null);
				closed.setText(teamName);
				closed.setFont(font);
				closed.setForeground(teamColor(own));
				closed.setOpaque(false);
				closed.setBackground(teamSelect.getBackground());
				closed.setBorder(null);
				closed.setPreferredSize(new Dimension(rowWidth, closed.getPreferredSize().height));
				return closed;
			}
			place.setFont(font);
			name.setFont(font);
			score.setFont(font);
			place.setText(rankText);
			place.setForeground(rankColor(rankText));
			place.setVisible(!rankText.isEmpty());
			if (rankText.isEmpty())
			{
				place.setPreferredSize(null);
			}
			else
			{
				place.setPreferredSize(new Dimension(rankSlot, place.getPreferredSize().height));
			}
			name.setForeground(teamColor(own));
			score.setText(pointsText);
			score.setForeground(PanelColors.TEAM_POINTS);
			score.setVisible(!pointsText.isEmpty());
			row.setOpaque(true);
			row.setBackground(selected ? PanelColors.TEAM_DROPDOWN_HOVER : PanelColors.TEAM_SELECTOR_DROPDOWN_BACKGROUND);
			row.setBorder(new EmptyBorder(3, 6, 3, 6));
			name.setText(teamName);
			row.setPreferredSize(null);
			row.setPreferredSize(new Dimension(rowWidth, row.getPreferredSize().height));
			return row;
		}
	}

	static int dropdownRowWidth(FontMetrics metrics, int rankSlot, String teamName, String pointsText)
	{
		if (metrics == null)
		{
			return 0;
		}
		int width = 12;
		if (rankSlot > 0)
		{
			width += rankSlot + 6;
		}
		if (teamName != null && !teamName.isEmpty())
		{
			width += metrics.stringWidth(teamName);
		}
		if (pointsText != null && !pointsText.isEmpty())
		{
			width += 6 + metrics.stringWidth(pointsText);
		}
		return width;
	}

	private List<EventTeam> standingTeams(EventBoard board)
	{
		List<EventTeam> teams = plugin.teams();
		if ((teams == null || teams.isEmpty()) && board != null && board.teams != null)
		{
			return board.teams;
		}
		return teams == null ? List.of() : teams;
	}

	static String placeLabel(String rank, List<EventTeam> teams)
	{
		String place = rank == null ? "" : rank.trim();
		if (place.isEmpty() || "WINNER".equals(place) || teams == null)
		{
			return place;
		}
		int count = 0;
		for (EventTeam team : teams)
		{
			if (team != null && team.rank != null && place.equals(team.rank.trim()))
			{
				count++;
			}
		}
		return count > 1 ? "Tied " + place : place;
	}

	static int rankSlotWidth(FontMetrics metrics, List<EventTeam> teams)
	{
		if (metrics == null)
		{
			return 0;
		}
		int width = metrics.stringWidth("WINNER");
		if (teams == null)
		{
			return width;
		}
		for (EventTeam team : teams)
		{
			String label = placeLabel(team == null ? null : team.rank, teams);
			if (!label.isEmpty())
			{
				width = Math.max(width, metrics.stringWidth(label));
			}
		}
		return width;
	}

	private void showRank(EventBoard board)
	{
		String place = placeLabel(board == null ? null : board.rank, standingTeams(board));
		if (place.isEmpty())
		{
			clearRank();
			return;
		}
		Color color = rankColor(place);
		String hex = String.format("#%06X", color.getRGB() & 0xFFFFFF);
		rank.setForeground(color);
		rank.setText("<html><nobr><b><span style='color: " + hex + "'>" + escape(place) + "</span></b></nobr></html>");
		rank.setVisible(true);
		syncPlaceRow();
	}

	private void showPoints(EventBoard board)
	{
		if (board != null && board.maxPoints != null)
		{
			maxPoints = board.maxPoints;
		}
		showScore(board == null ? null : board.points);
	}

	void showScore(Double current)
	{
		String label = pointsLabel(current, maxPoints);
		if (label.isEmpty())
		{
			clearPoints();
			return;
		}
		points.setForeground(PanelColors.TEAM_POINTS);
		points.setText("<html><nobr><b><span style='color: " + hex(PanelColors.TEAM_POINTS) + "'>" + escape(label) + "</span></b></nobr></html>");
		points.setVisible(true);
		syncPlaceRow();
		refreshTeamMenu();
	}

	private void clearRank()
	{
		rank.setText("");
		rank.setVisible(false);
		syncPlaceRow();
	}

	private void clearPoints()
	{
		maxPoints = null;
		points.setText("");
		points.setVisible(false);
		syncPlaceRow();
	}

	private void syncPlaceRow()
	{
		place.setVisible(rank.isVisible() || points.isVisible());
	}

	static String pointsLabel(Double current, Double max)
	{
		if (current == null || max == null)
		{
			return "";
		}
		return Math.round(current) + "/" + Math.round(max);
	}

	static String tilePointsLabel(EventTile tile)
	{
		if (tile == null || tile.points == null || tile.items == null || tile.items.isEmpty())
		{
			return "";
		}
		return Long.toString(Math.round(tile.points));
	}

	private static JPanel titleRow(EventTile tile)
	{
		JPanel row = new FitWidth(new BorderLayout(8, 0));
		row.setOpaque(false);
		String pointsText = tilePointsLabel(tile);
		EllipsisLabel title = new EllipsisLabel(TileText.tileTitle(tile), true);
		title.setForeground(PanelColors.TILE_NAME);
		row.add(title, BorderLayout.CENTER);
		if (!pointsText.isEmpty())
		{
			JLabel points = new TipLabel("<html><nobr><b><span style='color: " + hex(PanelColors.TILE_POINTS) + "'>" + escape(pointsText) + "</span></b></nobr></html>");
			points.setForeground(PanelColors.TILE_POINTS);
			points.setHorizontalAlignment(JLabel.RIGHT);
			points.setVerticalAlignment(JLabel.TOP);
			points.setToolTipText("Tile points");
			row.add(points, BorderLayout.EAST);
		}
		return row;
	}

	static Color rankColor(String place)
	{
		String rank = place == null ? "" : place.trim();
		if (rank.startsWith("Tied "))
		{
			rank = rank.substring(5);
		}
		if ("WINNER".equals(rank) || "1st".equals(rank))
		{
			return PanelColors.TEAM_RANK_FIRST;
		}
		if ("2nd".equals(rank))
		{
			return PanelColors.TEAM_RANK_SECOND;
		}
		if ("3rd".equals(rank))
		{
			return PanelColors.TEAM_RANK_THIRD;
		}
		return PanelColors.TEAM_RANK_DEFAULT;
	}

	private static EventTile tileAt(List<EventTile> tiles, int row, int col)
	{
		if (tiles == null)
		{
			return null;
		}
		for (EventTile tile : tiles)
		{
			if (tile != null && tile.row == row && tile.col == col)
			{
				return tile;
			}
		}
		return null;
	}

	private static Color tileColor(EventTile tile)
	{
		if (tile.complete)
		{
			return PanelColors.BOARD_TILE_COMPLETE_BACKGROUND;
		}
		if (tile.partial)
		{
			return PanelColors.BOARD_TILE_PARTIAL_BACKGROUND;
		}
		return PanelColors.BOARD_TILE_INCOMPLETE_BACKGROUND;
	}

	private static Border tileBorder(EventTile tile)
	{
		if (tile != null && tile.complete)
		{
			return COMPLETE_BORDER;
		}
		if (tile != null && tile.partial)
		{
			return PARTIAL_BORDER;
		}
		return INCOMPLETE_BORDER;
	}

	private JPanel itemCard(EventTile tile, EventItem item)
	{
		String tip = itemTip(item);
		JPanel card = new FitWidth(new BorderLayout(6, 0));
		card.setBackground(PanelColors.TILE_ITEM_CARD_BACKGROUND);
		card.setBorder(ITEM_BORDER);
		card.setAlignmentX(LEFT_ALIGNMENT);
		hover(card, tip);

		Integer itemId = firstId(item.runeliteIds);
		JLabel icon = new TipLabel();
		icon.setPreferredSize(new Dimension(32, 32));
		icon.setHorizontalAlignment(JLabel.CENTER);
		icon.setVerticalAlignment(JLabel.CENTER);
		AsyncBufferedImage image = itemImage(itemId);
		if (image != null)
		{
			image.addTo(icon);
		}
		hover(icon, tip);
		card.add(icon, BorderLayout.WEST);

		JLabel name = new TipLabel(TileText.itemName(item, id -> itemNames.get(id)));
		name.setVerticalAlignment(JLabel.CENTER);
		name.setForeground(PanelColors.TILE_ITEM_NAME);
		hover(name, tip);
		card.add(name, BorderLayout.CENTER);

		JPanel count = countColumn(tile, item);
		hover(count, tip);
		card.add(count, BorderLayout.EAST);
		return card;
	}

	private JPanel countColumn(EventTile tile, EventItem item)
	{
		JLabel count = new TipLabel(TileText.itemFraction(tile, item));
		count.setForeground(fractionColor(item));
		count.setHorizontalAlignment(JLabel.RIGHT);
		String pending = TileText.pendingText(item);
		if (pending.isEmpty())
		{
			count.setBorder(new EmptyBorder(0, 4, 0, 0));
			JPanel holder = new TipPanel(new BorderLayout());
			holder.setOpaque(false);
			holder.add(count, BorderLayout.CENTER);
			return holder;
		}
		JLabel pendingLabel = new TipLabel(pending);
		pendingLabel.setForeground(PanelColors.TILE_ITEM_COUNT_PENDING);
		pendingLabel.setHorizontalAlignment(JLabel.RIGHT);
		JPanel column = new TipPanel();
		column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
		column.setOpaque(false);
		column.setBorder(new EmptyBorder(0, 4, 0, 0));
		count.setAlignmentX(RIGHT_ALIGNMENT);
		pendingLabel.setAlignmentX(RIGHT_ALIGNMENT);
		column.add(count);
		column.add(pendingLabel);
		return column;
	}

	static String itemTip(EventItem item)
	{
		List<String> sources = TileText.sourceNames(item);
		List<String> approved = groupedNames(dropNames(item == null ? null : item.approvedBy));
		List<String> pending = groupedNames(dropNames(item == null ? null : item.pendingBy));
		if (sources.isEmpty() && approved.isEmpty() && pending.isEmpty())
		{
			return "";
		}
		StringBuilder tip = new StringBuilder("<html>");
		boolean section = false;
		if (!sources.isEmpty())
		{
			appendTitle(tip, "Allowed from", PanelColors.TILE_TOOLTIP_TITLES);
			appendNames(tip, sources, PanelColors.TILE_TOOLTIP_SOURCE_NAME);
			section = true;
		}
		if (!approved.isEmpty())
		{
			if (section)
			{
				tip.append("<br><br>");
			}
			appendTitle(tip, "Approved submissions", PanelColors.TILE_TOOLTIP_TITLES);
			appendNames(tip, approved, PanelColors.TILE_TOOLTIP_APPROVED_NAME);
			section = true;
		}
		if (!pending.isEmpty())
		{
			if (section)
			{
				tip.append("<br><br>");
			}
			appendTitle(tip, "Pending submissions", PanelColors.TILE_TOOLTIP_TITLES);
			appendNames(tip, pending, PanelColors.TILE_TOOLTIP_PENDING_NAME);
		}
		tip.append("</html>");
		return tip.toString();
	}

	private static void appendTitle(StringBuilder tip, String title, Color color)
	{
		tip.append("<b><font color='").append(hex(color)).append("'>").append(title).append("</font></b>");
	}

	private static void appendNames(StringBuilder tip, List<String> names, Color color)
	{
		for (String name : names)
		{
			tip.append("<br><font color='").append(hex(color)).append("'>").append(escape(name)).append("</font>");
		}
	}

	private static List<String> groupedNames(List<String> names)
	{
		if (names.isEmpty())
		{
			return List.of();
		}
		Map<String, Integer> counts = new LinkedHashMap<>();
		for (String name : names)
		{
			counts.put(name, counts.getOrDefault(name, 0) + 1);
		}
		List<String> out = new ArrayList<>();
		for (Map.Entry<String, Integer> entry : counts.entrySet())
		{
			if (entry.getValue() == 1)
			{
				out.add(entry.getKey());
			}
			else
			{
				out.add(entry.getKey() + " ×" + entry.getValue());
			}
		}
		return out;
	}

	private static List<String> dropNames(List<String> names)
	{
		if (names == null || names.isEmpty())
		{
			return List.of();
		}
		List<String> out = new ArrayList<>();
		for (String name : names)
		{
			if (name != null && !name.isBlank())
			{
				out.add(name);
			}
		}
		return out;
	}

	private static void hover(JComponent component, String tip)
	{
		if (tip != null && !tip.isEmpty())
		{
			component.setToolTipText(tip);
		}
		for (Component child : component.getComponents())
		{
			if (child instanceof JComponent)
			{
				hover((JComponent) child, tip);
			}
		}
	}

	private static Color fractionColor(EventItem item)
	{
		if (item.approved > 0)
		{
			return PanelColors.TILE_ITEM_COUNT_APPROVED;
		}
		return PanelColors.TILE_ITEM_COUNT_NONE;
	}

	private static JPanel statusLine(EventTile tile)
	{
		JPanel row = new FitWidth(new BorderLayout(8, 0));
		row.setOpaque(false);
		row.add(statusLabel(tile), BorderLayout.CENTER);
		return row;
	}

	private static JLabel statusLabel(EventTile tile)
	{
		String progress = TileText.progress(tile);
		String html = "<span style='color: " + statusColor(tile) + "'>" + escape(statusText(tile)) + "</span>";
		if (!progress.isEmpty())
		{
			html += "<span style='color: " + hex(PanelColors.TILE_PROGRESS) + "'> - " + escape(progress) + "</span>";
		}
		JLabel label = new ShrinkLabel("<html><nobr>" + html + "</nobr></html>");
		label.setVerticalAlignment(JLabel.CENTER);
		String requirement = TileText.requirement(tile);
		if (!requirement.isEmpty())
		{
			label.setToolTipText(requirement);
		}
		return label;
	}

	private static String statusColor(EventTile tile)
	{
		if (tile.complete)
		{
			return hex(PanelColors.TILE_COMPLETE_STATUS);
		}
		if (tile.partial)
		{
			return hex(PanelColors.TILE_PARTIAL_STATUS);
		}
		return hex(PanelColors.TILE_INCOMPLETE_STATUS);
	}

	private static String hex(Color color)
	{
		return String.format("#%06X", color.getRGB() & 0xFFFFFF);
	}

	private static String tileTooltip(EventTile tile)
	{
		String progress = TileText.progress(tile);
		if (progress.isEmpty())
		{
			return TileText.tileTitle(tile) + " - " + statusText(tile);
		}
		return TileText.tileTitle(tile) + " - " + progress + " " + statusText(tile);
	}

	static int cellHeight(int cellWidth)
	{
		return Math.max(1, cellWidth * 3 / 4);
	}

	private static final class BoardGrid extends JPanel
	{
		private final int rows;
		private final int cols;
		private int cellWidth = 1;
		private int cellHeight = 1;
		private int gap = GRID_GAP;
		private int extra;

		private BoardGrid(int rows, int cols)
		{
			this.rows = rows;
			this.cols = cols;
			setAlignmentX(LEFT_ALIGNMENT);
			setBackground(PanelColors.BACKGROUND_COLOR);
		}

		private void fit(int width)
		{
			int gaps = Math.max(0, cols - 1);
			int nextGap = GRID_GAP;
			int nextCell = cols <= 0 ? 1 : (width - nextGap * gaps) / cols;
			if (nextCell < 1)
			{
				nextCell = 1;
			}
			int used = nextCell * cols + nextGap * gaps;
			if (used > width && gaps > 0)
			{
				nextGap = Math.max(0, (width - nextCell * cols) / gaps);
				used = nextCell * cols + nextGap * gaps;
			}
			int leftover = Math.max(0, width - used);
			if (gaps > 0 && leftover > 0)
			{
				nextGap += leftover / gaps;
				leftover %= gaps;
			}
			cellWidth = nextCell;
			cellHeight = EventPanel.cellHeight(nextCell);
			gap = nextGap;
			extra = leftover;
			int gridWidth = nextCell * cols + nextGap * gaps + leftover;
			int gridHeight = cellHeight * rows + nextGap * Math.max(0, rows - 1);
			Dimension size = new Dimension(Math.max(gridWidth, 1), Math.max(gridHeight, 1));
			setPreferredSize(size);
			setMinimumSize(size);
			setMaximumSize(size);
		}

		@Override
		public void doLayout()
		{
			int count = getComponentCount();
			int y = 0;
			for (int row = 0; row < rows; row++)
			{
				int x = 0;
				for (int col = 0; col < cols; col++)
				{
					int index = row * cols + col;
					if (index < count)
					{
						getComponent(index).setBounds(x, y, cellWidth, cellHeight);
					}
					x += cellWidth;
					if (col < cols - 1)
					{
						x += gap + (col < extra ? 1 : 0);
					}
				}
				y += cellHeight;
				if (row < rows - 1)
				{
					y += gap;
				}
			}
		}
	}

	private static final class ShrinkWidth extends JPanel
	{
		private ShrinkWidth(LayoutManager layout)
		{
			super(layout);
		}

		@Override
		public Dimension getPreferredSize()
		{
			Dimension size = super.getPreferredSize();
			size.width = 0;
			return size;
		}

		@Override
		public Dimension getMinimumSize()
		{
			Dimension size = super.getMinimumSize();
			size.width = 0;
			return size;
		}
	}

	static String ellipsize(String text, FontMetrics metrics, int width)
	{
		if (text == null || text.isEmpty())
		{
			return "";
		}
		if (metrics == null || width <= 0 || metrics.stringWidth(text) <= width)
		{
			return text;
		}
		String ellipsis = "...";
		int ellipsisWidth = metrics.stringWidth(ellipsis);
		if (ellipsisWidth >= width)
		{
			return ellipsis;
		}
		int low = 0;
		int high = text.length();
		while (low < high)
		{
			int mid = (low + high + 1) / 2;
			if (metrics.stringWidth(text.substring(0, mid) + ellipsis) <= width)
			{
				low = mid;
			}
			else
			{
				high = mid - 1;
			}
		}
		return text.substring(0, low) + ellipsis;
	}

	private static final class EllipsisLabel extends ShrinkLabel
	{
		private final String full;

		private EllipsisLabel(String text, boolean heading)
		{
			super(text == null ? "" : text);
			this.full = text == null ? "" : text;
			if (heading)
			{
				setFont(getFont().deriveFont(Font.BOLD));
			}
			addComponentListener(new ComponentAdapter()
			{
				@Override
				public void componentResized(ComponentEvent event)
				{
					fit();
				}
			});
		}

		private void fit()
		{
			int width = getWidth() - getInsets().left - getInsets().right;
			String shown = ellipsize(full, getFontMetrics(getFont()), width);
			if (!shown.equals(getText()))
			{
				setText(shown);
			}
			setToolTipText(shown.equals(full) ? null : full);
		}
	}

	private static class ShrinkLabel extends JLabel
	{
		private ShrinkLabel(String text)
		{
			super(text);
		}

		@Override
		public JToolTip createToolTip()
		{
			return panelToolTip(this);
		}

		@Override
		public Dimension getPreferredSize()
		{
			Dimension size = super.getPreferredSize();
			size.width = 0;
			return size;
		}

		@Override
		public Dimension getMinimumSize()
		{
			Dimension size = super.getMinimumSize();
			size.width = 0;
			return size;
		}
	}

	private static final class TipPanel extends JPanel
	{
		private TipPanel()
		{
			super();
		}

		private TipPanel(LayoutManager layout)
		{
			super(layout);
		}

		@Override
		public JToolTip createToolTip()
		{
			return panelToolTip(this);
		}
	}

	private static final class TipLabel extends JLabel
	{
		private TipLabel()
		{
			super();
		}

		private TipLabel(String text)
		{
			super(text);
		}

		private TipLabel(Icon icon)
		{
			super(icon);
		}

		@Override
		public JToolTip createToolTip()
		{
			return panelToolTip(this);
		}
	}

	private static final class TipButton extends JButton
	{
		private TipButton(Icon icon)
		{
			super(icon);
		}

		@Override
		public JToolTip createToolTip()
		{
			return panelToolTip(this);
		}
	}

	private static final class FitWidth extends JPanel
	{
		private FitWidth(LayoutManager layout)
		{
			super(layout);
			setAlignmentX(LEFT_ALIGNMENT);
		}

		@Override
		public JToolTip createToolTip()
		{
			return panelToolTip(this);
		}

		@Override
		public Dimension getMaximumSize()
		{
			Dimension size = getPreferredSize();
			size.width = Integer.MAX_VALUE;
			return size;
		}
	}

	private AsyncBufferedImage itemImage(Integer itemId)
	{
		if (itemId == null)
		{
			return null;
		}
		return itemImages.get(itemId);
	}

	private static Integer firstId(List<Integer> ids)
	{
		if (ids == null)
		{
			return null;
		}
		for (Integer id : ids)
		{
			if (id != null)
			{
				return id;
			}
		}
		return null;
	}

	private static String statusText(EventTile tile)
	{
		if (tile.complete)
		{
			return "Completed";
		}
		if (tile.partial)
		{
			return "Partially completed";
		}
		return "Not completed";
	}

	private static JLabel wrappingLabel(String text, boolean heading)
	{
		return wrappingLabel(text, heading, TEXT_WIDTH);
	}

	private static JLabel wrappingLabel(String text, boolean heading, int width)
	{
		JLabel label = new JLabel(wrappingHtml(text, heading, width));
		label.setAlignmentX(LEFT_ALIGNMENT);
		return label;
	}

	private static String wrappingHtml(String text, boolean heading)
	{
		return wrappingHtml(text, heading, TEXT_WIDTH);
	}

	private static String wrappingHtml(String text, boolean heading, int width)
	{
		String body = escape(text);
		if (heading)
		{
			body = "<b>" + body + "</b>";
		}
		return "<html><body style='width: " + width + "px'>" + body + "</body></html>";
	}

	private static JLabel centeredLabel(String text, boolean heading, Color color)
	{
		JLabel label = new JLabel(centeredHtml(text, heading, color));
		label.setForeground(color);
		label.setAlignmentX(CENTER_ALIGNMENT);
		label.setHorizontalAlignment(JLabel.CENTER);
		return label;
	}

	private static String centeredHtml(String text, boolean heading, Color color)
	{
		String body = escape(text);
		if (heading)
		{
			body = "<b>" + body + "</b>";
		}
		return "<html><body style='text-align: center; width: " + TEXT_WIDTH + "px; color: " + hex(color) + "'>" + body + "</body></html>";
	}

	private static String escape(String text)
	{
		if (text == null)
		{
			return "";
		}
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	boolean eventEnded()
	{
		if (stopped || (!connected && cells.isEmpty() && !fetching))
		{
			return false;
		}
		disconnect();
		return true;
	}

	void socketFinished()
	{
		if (stopped || !connected)
		{
			return;
		}
		connected = false;
		updateSessionButton();
	}

	void showViewedStandings()
	{
		if (stopped || !connected)
		{
			return;
		}
		showViewedTeam(null);
		refreshTeamMenu();
	}

	String tileTitle(long tileId)
	{
		EventTile tile = tileById(tileId);
		return tile == null ? "" : TileText.tileTitle(tile);
	}

	String itemLabel(long tileId, String itemKey)
	{
		EventTile tile = tileById(tileId);
		if (tile != null && tile.items != null)
		{
			for (EventItem item : tile.items)
			{
				if (item != null && itemKey != null && itemKey.equals(item.key))
				{
					return TileText.itemName(item, itemNames::get);
				}
			}
		}
		return TileText.catalogName(itemKey);
	}

	void applyProgress(long tileId, String itemKey, int approved, int pending, boolean complete, List<String> approvedBy, List<String> pendingBy)
	{
		if (stopped)
		{
			return;
		}
		for (Map.Entry<JPanel, EventTile> entry : cells.entrySet())
		{
			EventTile tile = entry.getValue();
			if (tile == null || tile.id != tileId)
			{
				continue;
			}
			if (tile.items != null)
			{
				for (EventItem item : tile.items)
				{
					if (item != null && itemKey != null && itemKey.equals(item.key))
					{
						item.approved = approved;
						item.pending = pending;
						if (approvedBy != null)
						{
							item.approvedBy = approvedBy;
						}
						if (pendingBy != null)
						{
							item.pendingBy = pendingBy;
						}
					}
				}
			}
			tile.complete = complete;
			tile.partial = !complete && approvedCount(tile) > 0;
			JPanel cell = entry.getKey();
			String tip = tileTooltip(tile);
			cell.setBackground(tileColor(tile));
			cell.setToolTipText(tip);
			if (cell.getComponentCount() == 1 && cell.getComponent(0) instanceof TileView)
			{
				((TileView) cell.getComponent(0)).setToolTipText(tip);
			}
			if (cell == selectedCell)
			{
				cell.setBorder(tileBorder(tile));
				selectedCell = null;
				select(cell);
			}
			else
			{
				cell.setBorder(tileBorder(tile));
			}
			return;
		}
	}

	private static int approvedCount(EventTile tile)
	{
		if (tile == null || tile.items == null)
		{
			return 0;
		}
		int count = 0;
		for (EventItem item : tile.items)
		{
			if (item != null)
			{
				count += item.approved;
			}
		}
		return count;
	}

	private EventTile tileById(long tileId)
	{
		for (EventTile tile : cells.values())
		{
			if (tile != null && tile.id == tileId)
			{
				return tile;
			}
		}
		return null;
	}

	private void updateSessionButton()
	{
		boolean cooling = coolingDown();
		String cooldownText = cooling ? cooldownLabel(cooldownUntil - System.currentTimeMillis()) : "";
		sessionButton.setText(connected ? "Disconnect" : (cooling ? cooldownText : "Connect"));
		reconnectButton.setText(cooling ? cooldownText : "Reconnect");
		boolean showReconnect = connected;
		if (showReconnect != (reconnectButton.getParent() != null))
		{
			if (showReconnect)
			{
				sessionButtons.setLayout(new GridLayout(1, 2, 8, 0));
				sessionButtons.add(reconnectButton);
			}
			else
			{
				sessionButtons.remove(reconnectButton);
				sessionButtons.setLayout(new GridLayout(1, 1));
			}
			sessionButtons.revalidate();
			sessionButtons.repaint();
		}
		boolean busy = stopped || fetching;
		boolean loggedIn = !plugin.atLoginScreen();
		boolean canConnect = plugin.connectAllowed();
		if (showReconnect)
		{
			sessionButton.setEnabled(!busy);
			reconnectButton.setEnabled(loggedIn && canConnect && !busy && !currentKey().isEmpty() && !cooling);
			return;
		}
		sessionButton.setEnabled(loggedIn && canConnect && !busy && !currentKey().isEmpty() && !cooling);
	}

	private enum Announce
	{
		NONE,
		OPEN,
		RECONNECT
	}
}
