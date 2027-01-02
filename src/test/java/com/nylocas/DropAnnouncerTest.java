package com.nylocas;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DropAnnouncerTest
{
	@Test
	public void skipsAnIncompleteTarget()
	{
		DropAnnouncer announcer = announcer(new AtomicLong(1));
		assertEquals(0, announcer.announce(null, 1, "key"));
		assertFalse(announcer.consume(1));
	}

	@Test
	public void postsTheDropBody() throws Exception
	{
		AtomicReference<Request> sent = new AtomicReference<>();
		CountDownLatch posted = new CountDownLatch(1);
		DropAnnouncer announcer = announcer(new AtomicLong(7), sent, posted);

		assertEquals(7, announcer.announce(target(), 3, "plugin_key_abc"));
		assertTrue(posted.await(2, TimeUnit.SECONDS));

		Request request = sent.get();
		assertEquals("POST", request.method());
		assertEquals(NylocasUrls.pluginDrop(), request.url().toString());
		assertEquals("Bearer plugin_key_abc", request.header("Authorization"));

		JsonObject body = new Gson().fromJson(body(request), JsonObject.class);
		assertEquals(4, body.get("tile_id").getAsLong());
		assertEquals(3, body.get("player_id").getAsLong());
		assertEquals("bandos_hilt", body.get("item").getAsString());
		assertEquals("bandos", body.get("source").getAsString());
		assertEquals(7, body.get("echo_id").getAsLong());
	}

	@Test
	public void consumeRemovesTheAnnouncedId()
	{
		AtomicLong ids = new AtomicLong(7);
		DropAnnouncer announcer = announcer(ids);
		assertEquals(7, announcer.announce(target(), 3, "key"));
		assertTrue(announcer.consume(7));
		assertFalse(announcer.consume(7));
	}

	@Test
	public void keepsTheLatestIds()
	{
		AtomicLong ids = new AtomicLong(1);
		DropAnnouncer announcer = announcer(ids);
		for (int i = 0; i < 32; i++)
		{
			announcer.announce(target(), 3, "key");
		}
		assertEquals(33, announcer.announce(target(), 3, "key"));
		assertFalse(announcer.consume(1));
		assertTrue(announcer.consume(2));
		assertTrue(announcer.consume(33));
	}

	private static DropAnnouncer announcer(AtomicLong ids)
	{
		return announcer(ids, new AtomicReference<>(), new CountDownLatch(1));
	}

	private static DropAnnouncer announcer(AtomicLong ids, AtomicReference<Request> sent, CountDownLatch posted)
	{
		OkHttpClient http = new OkHttpClient.Builder()
			.addInterceptor(chain ->
			{
				sent.set(chain.request());
				posted.countDown();
				return new Response.Builder()
					.request(chain.request())
					.protocol(Protocol.HTTP_1_1)
					.code(200)
					.message("OK")
					.body(ResponseBody.create(MediaType.parse("application/json"), ""))
					.build();
			})
			.build();
		return new DropAnnouncer(http, new Gson(), ids::getAndIncrement);
	}

	private static String body(Request request) throws IOException
	{
		Buffer buffer = new Buffer();
		request.body().writeTo(buffer);
		return buffer.readUtf8();
	}

	private static TileMatch.MatchedDrop target()
	{
		EventTile tile = new EventTile();
		tile.id = 4;
		EventItem item = new EventItem();
		item.key = "bandos_hilt";
		return new TileMatch.MatchedDrop(tile, item, "bandos");
	}
}
