package com.nylocas;

import com.google.gson.Gson;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.util.AsyncBufferedImage;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

@Slf4j
final class EventBoardClient
{
	private final OkHttpClient okHttpClient;
	private final Gson gson;
	private final ClientThread clientThread;
	private final ItemManager itemManager;
	private final Supplier<String> loggedInName;

	private static final int MAX_IMAGE_BYTES = 1 << 20;

	private final AtomicInteger generation = new AtomicInteger();
	private final Map<String, BufferedImage> imageCache = new ConcurrentHashMap<>();
	private final List<Call> imageCalls = new ArrayList<>();
	private Call fetchCall;
	private volatile boolean running;
	private String sessionKey = "";
	private volatile List<EventTile> matcherTiles = List.of();
	private volatile List<EventTile> catalog = List.of();
	private volatile List<EventTeam> teams = List.of();
	private volatile List<EventPlayer> players = List.of();
	private volatile String eventName = "";
	private volatile String teamName = "";
	private volatile long ownTeamId;
	private volatile String eventCode = "";
	private volatile String discordWebhookUrl = "";
	private volatile boolean eventLoaded;
	private volatile boolean eventStarted;
	private volatile Instant startsAt;
	private volatile Instant endsAt;
	private volatile Instant boardVisibleAt;

	EventBoardClient(OkHttpClient okHttpClient, Gson gson, ClientThread clientThread, ItemManager itemManager, Supplier<String> loggedInName)
	{
		this.okHttpClient = okHttpClient;
		this.gson = gson;
		this.clientThread = clientThread;
		this.itemManager = itemManager;
		this.loggedInName = loggedInName;
	}

	void start()
	{
		running = true;
	}

	void noteOwnProgress(long tileId, String itemKey, int approved, int pending, boolean complete, List<String> approvedBy, List<String> pendingBy)
	{
		int ticket = generation.get();
		clientThread.invoke(() ->
		{
			if (!running || ticket != generation.get())
			{
				return;
			}
			applyServerProgress(matcherTiles, tileId, itemKey, approved, pending, complete, approvedBy, pendingBy);
		});
	}

	void releaseReservation(long tileId, String itemKey)
	{
		clientThread.invoke(() -> releaseReservation(matcherTiles, tileId, itemKey));
	}

	void acknowledgeReservation(long tileId, String itemKey)
	{
		clientThread.invoke(() -> acknowledgeReservation(matcherTiles, tileId, itemKey));
	}

	static void reserve(EventItem item)
	{
		if (item == null)
		{
			return;
		}
		if (item.reserved == 0)
		{
			item.reservedBase = item.approved + item.pending;
		}
		item.reserved++;
	}

	static void applyServerProgress(List<EventTile> tiles, long tileId, String itemKey, int approved, int pending, boolean complete, List<String> approvedBy, List<String> pendingBy)
	{
		for (EventTile tile : tiles)
		{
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
						retireAcknowledged(item, approved + pending);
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
			tile.partial = !complete && hasApproved(tile);
			return;
		}
	}

	static boolean releaseReservation(List<EventTile> tiles, long tileId, String itemKey)
	{
		EventItem item = reservedItem(tiles, tileId, itemKey);
		if (item == null || item.reserved <= item.acknowledged)
		{
			return false;
		}
		item.reserved--;
		if (item.reserved == 0)
		{
			item.acknowledged = 0;
			item.reservedBase = 0;
		}
		return true;
	}

	static void acknowledgeReservation(List<EventTile> tiles, long tileId, String itemKey)
	{
		EventItem item = reservedItem(tiles, tileId, itemKey);
		if (item == null || item.reserved <= item.acknowledged)
		{
			return;
		}
		item.acknowledged++;
		retireAcknowledged(item, item.approved + item.pending);
	}

	static void carryReservations(List<EventTile> from, List<EventTile> to)
	{
		if (from == null || to == null)
		{
			return;
		}
		Map<Long, Map<String, EventItem>> reserved = new HashMap<>();
		for (EventTile tile : from)
		{
			if (tile == null || tile.items == null)
			{
				continue;
			}
			for (EventItem item : tile.items)
			{
				if (item == null || item.key == null || item.reserved <= 0)
				{
					continue;
				}
				Map<String, EventItem> items = reserved.computeIfAbsent(tile.id, id -> new HashMap<>());
				EventItem existing = items.get(item.key);
				if (existing == null)
				{
					EventItem copy = new EventItem();
					copy.reserved = item.reserved;
					copy.acknowledged = item.acknowledged;
					copy.reservedBase = item.reservedBase;
					items.put(item.key, copy);
					continue;
				}
				existing.reserved += item.reserved;
				existing.acknowledged += item.acknowledged;
				existing.reservedBase = Math.max(existing.reservedBase, item.reservedBase);
			}
		}
		for (EventTile tile : to)
		{
			if (tile == null || tile.items == null)
			{
				continue;
			}
			Map<String, EventItem> items = reserved.get(tile.id);
			if (items == null)
			{
				continue;
			}
			for (EventItem item : tile.items)
			{
				if (item == null || item.key == null)
				{
					continue;
				}
				EventItem carry = items.remove(item.key);
				if (carry == null)
				{
					continue;
				}
				item.reserved = carry.reserved;
				item.acknowledged = carry.acknowledged;
				item.reservedBase = carry.reservedBase;
				retireAcknowledged(item, item.approved + item.pending);
			}
		}
	}

	private static EventItem reservedItem(List<EventTile> tiles, long tileId, String itemKey)
	{
		if (tiles == null || itemKey == null)
		{
			return null;
		}
		EventItem first = null;
		for (EventTile tile : tiles)
		{
			if (tile == null || tile.id != tileId || tile.items == null)
			{
				continue;
			}
			for (EventItem item : tile.items)
			{
				if (item == null || !itemKey.equals(item.key))
				{
					continue;
				}
				if (first == null)
				{
					first = item;
				}
				if (item.reserved > item.acknowledged)
				{
					return item;
				}
			}
		}
		return first;
	}

	// An upload that already succeeded stays reserved until the server total grows past the total at reserve time.
	private static void retireAcknowledged(EventItem item, int serverSum)
	{
		if (item.acknowledged <= 0 || serverSum <= item.reservedBase)
		{
			return;
		}
		int retire = Math.min(item.acknowledged, serverSum - item.reservedBase);
		item.acknowledged -= retire;
		item.reserved -= retire;
		if (item.reserved < item.acknowledged)
		{
			item.reserved = item.acknowledged;
		}
		if (item.reserved < 0)
		{
			item.reserved = 0;
			item.acknowledged = 0;
		}
		item.reservedBase = serverSum;
	}

	private static boolean hasApproved(EventTile tile)
	{
		if (tile.items == null)
		{
			return false;
		}
		for (EventItem item : tile.items)
		{
			if (item != null && item.approved > 0)
			{
				return true;
			}
		}
		return false;
	}

	void clearSession()
	{
		generation.incrementAndGet();
		if (fetchCall != null)
		{
			fetchCall.cancel();
			fetchCall = null;
		}
		cancelImages();
		matcherTiles = List.of();
		catalog = List.of();
		teams = List.of();
		players = List.of();
		eventName = "";
		teamName = "";
		ownTeamId = 0;
		eventCode = "";
		discordWebhookUrl = "";
		eventLoaded = false;
		eventStarted = false;
		startsAt = null;
		endsAt = null;
		boardVisibleAt = null;
		sessionKey = "";
	}

	void stop()
	{
		running = false;
		generation.incrementAndGet();
		if (fetchCall != null)
		{
			fetchCall.cancel();
			fetchCall = null;
		}
		cancelImages();
		imageCache.clear();
		matcherTiles = List.of();
		catalog = List.of();
		teams = List.of();
		players = List.of();
		eventName = "";
		teamName = "";
		ownTeamId = 0;
		eventCode = "";
		discordWebhookUrl = "";
		eventLoaded = false;
		eventStarted = false;
		startsAt = null;
		endsAt = null;
		boardVisibleAt = null;
		sessionKey = "";
	}

	void refresh(EventPanel panel, int refreshTicket)
	{
		refresh(panel, refreshTicket, false, false, cacheBustNow(), false);
	}

	void refreshAtStart(EventPanel panel, int refreshTicket)
	{
		refresh(panel, refreshTicket, true, false, cacheBustAt(startsAt), false);
	}

	void refreshAtReveal(EventPanel panel, int refreshTicket)
	{
		refresh(panel, refreshTicket, false, true, cacheBustAt(boardVisibleAt), false);
	}

	private void refresh(EventPanel panel, int refreshTicket, boolean startRefresh, boolean revealRefresh, long cacheBust, boolean retried)
	{
		String key = sessionKey;
		if (!running || panel == null || key == null || key.isEmpty())
		{
			if (panel != null)
			{
				SwingUtilities.invokeLater(panel::refreshFailed);
			}
			return;
		}
		int ticket = generation.get();
		Request request = new Request.Builder()
			.url(NylocasUrls.pluginEventFresh(key, cacheBust))
			.header("Accept", "application/json")
			.build();
		okHttpClient.newCall(request).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException error)
			{
				if (call.isCanceled() || !running || ticket != generation.get())
				{
					return;
				}
				log.debug("Refresh event failed", error);
				SwingUtilities.invokeLater(panel::refreshFailed);
			}

			@Override
			public void onResponse(Call call, Response response) throws IOException
			{
				try (Response ignored = response)
				{
					if (call.isCanceled() || !running || ticket != generation.get())
					{
						return;
					}
					String body = response.body() == null ? "" : response.body().string();
					if (!response.isSuccessful())
					{
						log.debug("Refresh event {}", response.code());
						SwingUtilities.invokeLater(panel::refreshFailed);
						return;
					}
					EventBoard board = gson.fromJson(body, EventBoard.class);
					if (!retried && startRefresh && (board == null || !board.eventStarted))
					{
						refresh(panel, refreshTicket, true, false, cacheBustRetry(cacheBust), true);
						return;
					}
					if (!retried && revealRefresh && (board == null || board.boardHidden))
					{
						refresh(panel, refreshTicket, false, true, cacheBustRetry(cacheBust), true);
						return;
					}
					clientThread.invoke(() -> acceptFetched(panel, board, ticket, true, refreshTicket, startRefresh));
				}
			}
		});
	}

	private static long cacheBustAt(Instant at)
	{
		return at == null ? cacheBustNow() : at.toEpochMilli();
	}

	static long cacheBustNow()
	{
		return cacheBustBucket(System.currentTimeMillis());
	}

	static long cacheBustBucket(long millis)
	{
		return millis / 100L * 100L;
	}

	static long cacheBustRetry(long shared)
	{
		long now = cacheBustNow();
		return now == shared ? now + 100L : now;
	}

	private void deliver(EventPanel panel, EventBoard board, int ticket, boolean reopen, int refreshTicket)
	{
		List<EventTile> next = new ArrayList<>();
		if (board != null && board.viewTiles != null)
		{
			for (EventTile tile : board.viewTiles)
			{
				if (tile != null)
				{
					next.add(tile);
				}
			}
		}
		if (!running || ticket != generation.get())
		{
			return;
		}
		// The panel keeps the fetched tiles. Proof reservations are copied onto the matcher list on the client thread.
		clientThread.invoke(() -> installMatcherTiles(next, ticket));
		players = copyPlayers(board);
		teams = copyTeams(board);
		catalog = board == null || board.catalog == null ? List.of() : copyTiles(board.catalog);
		eventName = board == null || board.eventName == null ? "" : board.eventName;
		teamName = board == null || board.boundTeamName == null ? "" : board.boundTeamName;
		ownTeamId = EventPlayer.teamId(players, loggedInName.get());
		if (ownTeamId == 0)
		{
			ownTeamId = ownTeamIdOf(teams, teamName);
		}
		eventCode = codeOf(board);
		discordWebhookUrl = webhookOf(board);
		eventStarted = board != null && board.eventStarted;
		startsAt = EventTime.parse(board == null ? null : board.startsAt);
		endsAt = EventTime.parse(board == null ? null : board.endsAt);
		boardVisibleAt = EventTime.parse(board == null ? null : board.boardVisibleAt);
		eventLoaded = true;
		if (!running || ticket != generation.get())
		{
			return;
		}
		List<EventTile> pictures = catalog.isEmpty() ? next : catalog;
		loadTileImages(pictures, ticket, imagesByUrl -> showLoaded(panel, board, pictures, imagesByUrl, ticket, reopen, refreshTicket));
	}

	private void installMatcherTiles(List<EventTile> fetched, int ticket)
	{
		if (!running || ticket != generation.get() || fetched == null)
		{
			return;
		}
		List<EventTile> installed = copyTiles(fetched);
		carryReservations(matcherTiles, installed);
		matcherTiles = installed;
	}

	List<EventTile> matcherTiles()
	{
		return matcherTiles;
	}

	List<EventTeam> teams()
	{
		return teams;
	}

	long ownTeamId()
	{
		return ownTeamId;
	}

	EventTeam team(long teamId)
	{
		return teamById(teamId);
	}

	List<EventTile> viewTiles(long teamId)
	{
		EventTeam team = teamById(teamId);
		if (team == null)
		{
			return List.of();
		}
		return EventBoard.mergeViewTiles(catalog, copyTiles(team.tiles == null ? List.of() : team.tiles), team.openRow);
	}

	boolean isOwnTeam(long teamId, String name)
	{
		if (teamId != 0 && ownTeamId != 0)
		{
			return teamId == ownTeamId;
		}
		return name != null && !name.isEmpty() && name.equals(teamName);
	}

	String tileTitle(long teamId, long tileId)
	{
		EventTile tile = teamTile(teamId, tileId);
		if (tile == null)
		{
			tile = tileById(matcherTiles, tileId);
		}
		return tile == null ? "" : TileText.tileTitle(tile);
	}

	boolean noteTeamProgress(long teamId, long tileId, String itemKey, int approved, int pending, boolean complete, List<String> approvedBy, List<String> pendingBy, Integer openRow, Double points)
	{
		EventTeam team = teamById(teamId);
		if (team == null)
		{
			return false;
		}
		if (openRow != null)
		{
			team.openRow = openRow;
		}
		if (points != null)
		{
			team.points = points;
		}
		if (team.tiles == null)
		{
			return false;
		}
		EventTile tile = tileById(team.tiles, tileId);
		if (tile == null)
		{
			return false;
		}
		applyServerProgress(team.tiles, tileId, itemKey, approved, pending, complete, approvedBy, pendingBy);
		return true;
	}

	void noteStandings(List<EventWebsocket.TeamRank> ranks, List<EventWebsocket.Score> scores)
	{
		if (ranks != null)
		{
			for (EventWebsocket.TeamRank teamRank : ranks)
			{
				if (teamRank == null)
				{
					continue;
				}
				EventTeam team = teamById(teamRank.teamId);
				if (team != null && teamRank.rank != null)
				{
					team.rank = teamRank.rank;
				}
			}
		}
		if (scores != null)
		{
			for (EventWebsocket.Score score : scores)
			{
				if (score == null)
				{
					continue;
				}
				EventTeam team = teamById(score.teamId);
				if (team != null)
				{
					team.points = score.points;
				}
			}
		}
	}

	List<EventPlayer> players()
	{
		return players;
	}

	String eventName()
	{
		return eventName;
	}

	String teamName()
	{
		return teamName;
	}

	String eventCode()
	{
		return eventCode;
	}

	String discordWebhookUrl()
	{
		return discordWebhookUrl;
	}

	void noteEventCode(String code)
	{
		eventCode = code == null ? "" : code.trim();
		eventStarted = true;
	}

	void noteDiscordWebhook(String url)
	{
		discordWebhookUrl = url == null ? "" : url.trim();
	}

	boolean eventLoaded()
	{
		return eventLoaded;
	}

	boolean eventStarted()
	{
		return eventStarted;
	}

	Instant startsAt()
	{
		return startsAt;
	}

	Instant endsAt()
	{
		return endsAt;
	}

	boolean beforeStart()
	{
		return EventTime.beforeStart(startsAt, Instant.now());
	}

	boolean afterEnd()
	{
		return EventTime.afterEnd(endsAt, Instant.now());
	}

	String itemName(int id)
	{
		String name = itemManager.getItemComposition(id).getName();
		if (name == null || name.isEmpty() || "null".equals(name))
		{
			return null;
		}
		return name;
	}

	boolean fetch(String key, EventPanel panel, boolean connectAllowed)
	{
		return fetch(key, panel, connectAllowed, false, false);
	}

	boolean fetchFresh(String key, EventPanel panel, boolean connectAllowed)
	{
		return fetch(key, panel, connectAllowed, false, true);
	}

	boolean fetchForReconnect(String key, EventPanel panel, boolean connectAllowed)
	{
		return fetch(key, panel, connectAllowed, true, true);
	}

	private boolean fetch(String key, EventPanel panel, boolean connectAllowed, boolean keepOnFailure, boolean fresh)
	{
		if (!connectAllowed)
		{
			panel.showStatus(EventPanel.CONNECT_HINT);
			return false;
		}
		sessionKey = key;
		int ticket = generation.incrementAndGet();
		cancelImages();
		if (fetchCall != null)
		{
			fetchCall.cancel();
		}
		String url = fresh
			? NylocasUrls.pluginEventFresh(key, cacheBustNow())
			: NylocasUrls.pluginEvent(key);
		Request request = new Request.Builder()
			.url(url)
			.header("Accept", "application/json")
			.build();
		fetchCall = okHttpClient.newCall(request);
		fetchCall.enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException error)
			{
				if (call.isCanceled() || !running)
				{
					return;
				}
				log.debug("Fetch event failed", error);
				SwingUtilities.invokeLater(() -> fetchFailed(panel, keepOnFailure, EventPanel.CONNECT_FAILED));
			}

			@Override
			public void onResponse(Call call, Response response) throws IOException
			{
				try (Response ignored = response)
				{
					if (call.isCanceled() || !running || ticket != generation.get())
					{
						return;
					}
					String body = response.body() == null ? "" : response.body().string();
					if (!running)
					{
						return;
					}
					if (!response.isSuccessful())
					{
						String message = errorMessage(body);
						boolean retry = keepOnFailure && response.code() != 401 && response.code() != 400;
						SwingUtilities.invokeLater(() -> fetchFailed(panel, retry, message));
						return;
					}
					EventBoard board = gson.fromJson(body, EventBoard.class);
					clientThread.invoke(() -> acceptFetched(panel, board, ticket, keepOnFailure));
				}
			}
		});
		return true;
	}

	private static void fetchFailed(EventPanel panel, boolean keepOnFailure, String message)
	{
		if (keepOnFailure)
		{
			panel.reconnectFetchFailed();
			return;
		}
		panel.showStatus(message);
	}

	private void acceptFetched(EventPanel panel, EventBoard board, int ticket, boolean keepOnFailure)
	{
		acceptFetched(panel, board, ticket, keepOnFailure, 0, false);
	}

	private void acceptFetched(EventPanel panel, EventBoard board, int ticket, boolean keepOnFailure, int refreshTicket)
	{
		acceptFetched(panel, board, ticket, keepOnFailure, refreshTicket, false);
	}

	private void acceptFetched(EventPanel panel, EventBoard board, int ticket, boolean keepOnFailure, int refreshTicket, boolean startRefresh)
	{
		if (!running || ticket != generation.get())
		{
			return;
		}
		if (board == null || !board.bindOwnTeam(loggedInName.get()))
		{
			SwingUtilities.invokeLater(() ->
			{
				if (!running || ticket != generation.get())
				{
					return;
				}
				if (keepOnFailure && refreshTicket != 0 && !startRefresh)
				{
					panel.refreshFailed();
					return;
				}
				panel.notOnTeam();
			});
			return;
		}
		boolean reopen = !startRefresh && (!keepOnFailure || refreshTicket == 0);
		deliver(panel, board, ticket, reopen, refreshTicket);
	}

	private void loadTileImages(List<EventTile> boardTiles, int ticket, Consumer<Map<String, BufferedImage>> done)
	{
		if (!running || ticket != generation.get())
		{
			return;
		}
		Map<String, BufferedImage> images = new ConcurrentHashMap<>();
		Set<String> urls = new LinkedHashSet<>();
		for (EventTile tile : boardTiles)
		{
			String primary = TileImages.imageUrl(tile);
			if (TileImages.allowed(primary))
			{
				urls.add(primary);
			}
			String itemIcon = TileImages.itemIconUrl(tile);
			if (itemIcon != null && !itemIcon.equals(primary) && TileImages.allowed(itemIcon))
			{
				urls.add(itemIcon);
			}
		}
		List<String> missing = new ArrayList<>();
		for (String url : urls)
		{
			BufferedImage cached = imageCache.get(url);
			if (cached != null)
			{
				images.put(url, cached);
			}
			else
			{
				missing.add(url);
			}
		}
		if (missing.isEmpty())
		{
			done.accept(images);
			return;
		}
		List<CompletableFuture<Void>> jobs = new ArrayList<>();
		for (String url : missing)
		{
			if (!running || ticket != generation.get())
			{
				break;
			}
			CompletableFuture<Void> job = new CompletableFuture<>();
			jobs.add(job);
			Request request = new Request.Builder()
				.url(url)
				.header("Accept", "image/*")
				.build();
			Call call = okHttpClient.newCall(request);
			synchronized (imageCalls)
			{
				imageCalls.add(call);
			}
			call.enqueue(new Callback()
			{
				@Override
				public void onFailure(Call call, IOException error)
				{
					if (!call.isCanceled())
					{
						log.debug("Tile image {}", url, error);
					}
					finishImage(call, job);
				}

				@Override
				public void onResponse(Call call, Response response)
				{
					try (Response ignored = response)
					{
						BufferedImage image = readImage(response);
						if (image != null)
						{
							if (imageCache.size() >= 128)
							{
								imageCache.clear();
							}
							imageCache.put(url, image);
							images.put(url, image);
						}
					}
					catch (IOException ex)
					{
						log.debug("Tile image {}", url, ex);
					}
					finally
					{
						finishImage(call, job);
					}
				}
			});
		}
		CompletableFuture.allOf(jobs.toArray(CompletableFuture[]::new)).whenComplete((ignored, error) ->
		{
			if (!running || ticket != generation.get())
			{
				return;
			}
			done.accept(images);
		});
	}

	private void showLoaded(EventPanel panel, EventBoard loaded, List<EventTile> boardTiles, Map<String, BufferedImage> imagesByUrl, int ticket, boolean reopen, int refreshTicket)
	{
		if (!running || ticket != generation.get())
		{
			return;
		}
		clientThread.invoke(() ->
		{
			if (!running || ticket != generation.get())
			{
				return;
			}
			Map<Integer, String> names = new HashMap<>();
			Map<Integer, AsyncBufferedImage> images = new HashMap<>();
			Map<Long, TileImages.Image> tileImages = tileImagesFor(boardTiles, imagesByUrl);
			for (EventTile tile : boardTiles)
			{
				if (tile.items != null)
				{
					for (EventItem item : tile.items)
					{
						if (item == null || item.runeliteIds == null)
						{
							continue;
						}
						for (Integer id : item.runeliteIds)
						{
							if (id == null || names.containsKey(id))
							{
								continue;
							}
							String name = itemName(id);
							if (name != null)
							{
								names.put(id, name);
							}
							try
							{
								images.put(id, itemManager.getImage(id));
							}
							catch (RuntimeException ex)
							{
								log.debug("Item image {}", id, ex);
							}
						}
					}
				}
				if (tileImages.containsKey(tile.id))
				{
					continue;
				}
				Integer id = TileImages.runeLiteId(tile);
				if (id == null)
				{
					continue;
				}
				try
				{
					TileImages.Image tileImage = TileImages.image(tile, itemManager.getImage(id), true);
					if (tileImage != null)
					{
						tileImages.put(tile.id, tileImage);
					}
				}
				catch (RuntimeException ex)
				{
					log.debug("Item image {}", id, ex);
				}
			}
			SwingUtilities.invokeLater(() -> panel.showBoard(loaded, names, images, tileImages, reopen, refreshTicket));
		});
	}

	private static Map<Long, TileImages.Image> tileImagesFor(List<EventTile> boardTiles, Map<String, BufferedImage> images)
	{
		Map<Long, TileImages.Image> tileImages = new HashMap<>();
		if (images == null)
		{
			return tileImages;
		}
		for (EventTile tile : boardTiles)
		{
			if (tile == null)
			{
				continue;
			}
			String primary = TileImages.imageUrl(tile);
			BufferedImage image = primary == null ? null : images.get(primary);
			boolean itemIcon = false;
			if (image == null)
			{
				String fallback = TileImages.itemIconUrl(tile);
				if (fallback != null && !fallback.equals(primary))
				{
					image = images.get(fallback);
					itemIcon = image != null;
				}
			}
			TileImages.Image tileImage = TileImages.image(tile, image, itemIcon);
			if (tileImage != null)
			{
				tileImages.put(tile.id, tileImage);
			}
		}
		return tileImages;
	}

	private void finishImage(Call call, CompletableFuture<Void> job)
	{
		synchronized (imageCalls)
		{
			imageCalls.remove(call);
		}
		job.complete(null);
	}

	private void cancelImages()
	{
		List<Call> calls;
		synchronized (imageCalls)
		{
			calls = new ArrayList<>(imageCalls);
			imageCalls.clear();
		}
		for (Call call : calls)
		{
			call.cancel();
		}
	}

	private static BufferedImage readImage(Response response) throws IOException
	{
		if (!response.isSuccessful() || response.body() == null || !TileImages.allowed(response.request().url().toString()))
		{
			return null;
		}
		try (InputStream in = response.body().byteStream())
		{
			byte[] bytes = readAtMost(in, MAX_IMAGE_BYTES);
			if (bytes == null)
			{
				return null;
			}
			BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
			if (image == null || image.getWidth() < 1 || image.getHeight() < 1 || image.getWidth() > 1024 || image.getHeight() > 1024)
			{
				return null;
			}
			return image;
		}
	}

	private static byte[] readAtMost(InputStream in, int max) throws IOException
	{
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		byte[] buf = new byte[8192];
		int total = 0;
		int read;
		while ((read = in.read(buf)) >= 0)
		{
			if (total > max - read)
			{
				return null;
			}
			out.write(buf, 0, read);
			total += read;
		}
		return out.toByteArray();
	}

	private String errorMessage(String body)
	{
		String message = ErrorBody.message(gson, body);
		return message.isEmpty() ? EventPanel.CONNECT_FAILED : message;
	}

	private static String codeOf(EventBoard board)
	{
		if (board == null || board.eventCode == null)
		{
			return "";
		}
		return board.eventCode.trim();
	}

	private static String webhookOf(EventBoard board)
	{
		if (board == null || board.discordWebhookUrl == null)
		{
			return "";
		}
		return board.discordWebhookUrl.trim();
	}

	static List<EventTile> copyTiles(List<EventTile> source)
	{
		List<EventTile> copy = new ArrayList<>(source.size());
		for (EventTile tile : source)
		{
			copy.add(copyTile(tile));
		}
		return List.copyOf(copy);
	}

	private static EventTile copyTile(EventTile tile)
	{
		EventTile copy = new EventTile();
		copy.id = tile.id;
		copy.row = tile.row;
		copy.col = tile.col;
		copy.title = tile.title;
		copy.iconItem = tile.iconItem;
		copy.imageUrl = tile.imageUrl;
		copy.imageFit = tile.imageFit;
		copy.iconCount = tile.iconCount;
		copy.complete = tile.complete;
		copy.partial = tile.partial;
		copy.need = tile.need;
		copy.pool = tile.pool;
		copy.points = tile.points;
		if (tile.items == null)
		{
			return copy;
		}
		List<EventItem> items = new ArrayList<>(tile.items.size());
		for (EventItem item : tile.items)
		{
			items.add(item == null ? null : copyItem(item));
		}
		copy.items = items;
		return copy;
	}

	private static EventItem copyItem(EventItem item)
	{
		EventItem copy = new EventItem();
		copy.key = item.key;
		copy.count = item.count;
		copy.approved = item.approved;
		copy.pending = item.pending;
		copy.approvedBy = item.approvedBy == null ? null : new ArrayList<>(item.approvedBy);
		copy.pendingBy = item.pendingBy == null ? null : new ArrayList<>(item.pendingBy);
		copy.runeliteIds = item.runeliteIds == null ? null : new ArrayList<>(item.runeliteIds);
		copy.sources = item.sources == null ? null : new ArrayList<>(item.sources);
		return copy;
	}

	private EventTeam teamById(long teamId)
	{
		if (teamId == 0)
		{
			return null;
		}
		for (EventTeam team : teams)
		{
			if (team != null && team.id == teamId)
			{
				return team;
			}
		}
		return null;
	}

	private EventTile teamTile(long teamId, long tileId)
	{
		EventTeam team = teamById(teamId);
		if (team == null)
		{
			return null;
		}
		return tileById(team.tiles, tileId);
	}

	private static EventTile tileById(List<EventTile> tiles, long tileId)
	{
		if (tiles == null)
		{
			return null;
		}
		for (EventTile tile : tiles)
		{
			if (tile != null && tile.id == tileId)
			{
				return tile;
			}
		}
		return null;
	}

	private static long ownTeamIdOf(List<EventTeam> teams, String teamName)
	{
		if (teams == null || teamName == null || teamName.isEmpty())
		{
			return 0;
		}
		for (EventTeam team : teams)
		{
			if (team != null && teamName.equals(team.name))
			{
				return team.id;
			}
		}
		return 0;
	}

	static List<EventTeam> copyTeams(EventBoard board)
	{
		if (board == null || board.teams == null)
		{
			return List.of();
		}
		List<EventTeam> copy = new ArrayList<>();
		for (EventTeam team : board.teams)
		{
			if (team == null)
			{
				continue;
			}
			EventTeam next = new EventTeam();
			next.id = team.id;
			next.name = team.name;
			next.rank = team.rank;
			next.points = team.points;
			next.openRow = team.openRow;
			next.tiles = team.tiles == null ? List.of() : copyTiles(team.tiles);
			copy.add(next);
		}
		return List.copyOf(copy);
	}

	private static List<EventPlayer> copyPlayers(EventBoard board)
	{
		if (board == null || board.players == null)
		{
			return List.of();
		}
		List<EventPlayer> copy = new ArrayList<>();
		for (EventPlayer player : board.players)
		{
			if (player != null)
			{
				copy.add(player);
			}
		}
		return List.copyOf(copy);
	}
}
