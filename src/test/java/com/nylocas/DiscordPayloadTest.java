package com.nylocas;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class DiscordPayloadTest
{
	private final Gson gson = new Gson();

	@Test
	public void discordPayloadKeepsTheMessageAndDisablesMentions()
	{
		JsonObject payload = gson.fromJson(ProofCapture.discordPayload(gson, "Blue \"team\"\n**drop**"), JsonObject.class);

		assertEquals("Blue \"team\"\n**drop**", payload.get("content").getAsString());
		assertEquals(0, payload.getAsJsonObject("allowed_mentions").getAsJsonArray("parse").size());
	}

	@Test
	public void discordDropMessageNamesTeamPlayerItemAndSource()
	{
		assertEquals(
			"## Blue\n**Zezima** has received: **Bandos hilt** from **General Graardor**",
			ProofCapture.discordDropMessage("Blue", "Zezima", "Bandos hilt", "General Graardor"));
	}
}
