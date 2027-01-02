package com.nylocas;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import okhttp3.MultipartBody;
import okio.Buffer;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ProofCaptureTest
{
	@Test
	public void proofBodyOmitsCompletionsWhenMissing() throws Exception
	{
		byte[] png = "png-bytes".getBytes(StandardCharsets.US_ASCII);
		MultipartBody body = ProofCapture.proofBody(png, target(), 3, null);

		assertEquals(MultipartBody.FORM, body.type());
		assertEquals(5, body.size());
		assertEquals("4", field(body, "tile_id"));
		assertEquals("3", field(body, "player_id"));
		assertEquals("bandos_hilt", field(body, "item"));
		assertEquals("bandos", field(body, "source"));
		assertNull(field(body, "completions"));
		assertFile(body, png);
	}

	@Test
	public void proofBodyIncludesCompletionsWhenPresent() throws Exception
	{
		byte[] png = "png-bytes".getBytes(StandardCharsets.US_ASCII);
		MultipartBody body = ProofCapture.proofBody(png, target(), 3, 12);

		assertEquals(6, body.size());
		assertEquals("12", field(body, "completions"));
		assertFile(body, png);
	}

	private static void assertFile(MultipartBody body, byte[] png) throws IOException
	{
		MultipartBody.Part file = part(body, "file");
		String disposition = file.headers().get("Content-Disposition");
		assertTrue(disposition.contains("filename=\"proof.png\""));
		assertEquals("image/png", file.body().contentType().toString());
		assertArrayEquals(png, bytes(file));
	}

	private static String field(MultipartBody body, String name) throws IOException
	{
		MultipartBody.Part part = part(body, name);
		return part == null ? null : new String(bytes(part), StandardCharsets.UTF_8);
	}

	private static MultipartBody.Part part(MultipartBody body, String name)
	{
		for (int i = 0; i < body.size(); i++)
		{
			MultipartBody.Part part = body.part(i);
			String disposition = part.headers().get("Content-Disposition");
			if (disposition != null && disposition.contains("name=\"" + name + "\""))
			{
				return part;
			}
		}
		return null;
	}

	private static byte[] bytes(MultipartBody.Part part) throws IOException
	{
		Buffer buffer = new Buffer();
		part.body().writeTo(buffer);
		return buffer.readByteArray();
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
