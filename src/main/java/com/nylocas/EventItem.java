package com.nylocas;

import com.google.gson.annotations.SerializedName;
import java.util.List;

final class EventItem
{
	@SerializedName("item")
	String key;

	int count;
	int approved;
	int pending;

	@SerializedName("approved_by")
	List<String> approvedBy;

	@SerializedName("pending_by")
	List<String> pendingBy;
	// Proofs reserved on this client, on top of the server's approved and pending.
	transient int reserved;
	transient int acknowledged;
	transient int reservedBase;

	@SerializedName("runelite_ids")
	List<Integer> runeliteIds;

	List<EventSource> sources;
}
