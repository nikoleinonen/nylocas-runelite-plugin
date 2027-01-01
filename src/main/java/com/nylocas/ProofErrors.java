package com.nylocas;

final class ProofErrors
{
	static final String MANUAL = "Failed to submit screenshot automatically. Please submit it manually.";
	static final String TILE_COMPLETE = "Failed to submit screenshot automatically, tile is completed.";
	static final String TOO_LARGE = "Failed to submit screenshot automatically, the screenshot is too large.";
	static final String RATE_LIMITED = "Rate limit exceeded. If you believe this happened during normal use, please report the issue on GitHub or Discord.";
	static final String EVENT_ENDED = "The event has ended.";
	static final String KEY_REJECTED = "The key was rejected. Please request a new key from the organizer.";

	private ProofErrors()
	{
	}

	static boolean endsEvent(String error, boolean afterEnd)
	{
		if ("event has ended".equals(error))
		{
			return true;
		}
		return afterEnd && "unauthorized".equals(error);
	}

	static String line(String error)
	{
		if (error == null)
		{
			return MANUAL;
		}
		switch (error)
		{
			case "event has not started":
			case "row is locked":
			case "event has ended":
				return null;
			case "tile complete":
				return TILE_COMPLETE;
			case "image too large":
			case "body too large":
				return TOO_LARGE;
			case "rate limited":
				return RATE_LIMITED;
			default:
				return MANUAL;
		}
	}
}
