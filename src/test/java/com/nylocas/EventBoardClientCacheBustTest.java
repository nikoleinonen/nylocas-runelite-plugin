package com.nylocas;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

public class EventBoardClientCacheBustTest
{
	@Test
	public void bucketRoundsDownToHundredMillis()
	{
		assertEquals(1_735_760_000_100L, EventBoardClient.cacheBustBucket(1_735_760_000_100L));
		assertEquals(1_735_760_000_100L, EventBoardClient.cacheBustBucket(1_735_760_000_199L));
		assertEquals(1_735_760_000_200L, EventBoardClient.cacheBustBucket(1_735_760_000_200L));
	}

	@Test
	public void retryLeavesSharedInstant()
	{
		long shared = EventBoardClient.cacheBustNow();
		long retry = EventBoardClient.cacheBustRetry(shared);
		assertNotEquals(shared, retry);
		assertEquals(0L, retry % 100L);
	}
}
