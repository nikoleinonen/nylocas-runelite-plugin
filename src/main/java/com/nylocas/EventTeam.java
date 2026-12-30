package com.nylocas;

import com.google.gson.annotations.SerializedName;
import java.util.List;

final class EventTeam
{
	long id;
	String name;
	String rank;
	Double points;

	@SerializedName("open_row")
	int openRow;

	List<EventTile> tiles;
}
