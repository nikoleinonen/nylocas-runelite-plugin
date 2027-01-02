package com.nylocas;

import java.awt.Color;

import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.FontType;

@ConfigGroup(NylocasConfig.GROUP)
public interface NylocasConfig extends Config
{
	String GROUP = "nylocas-clan-events";
	String CONNECT = "connect";
	String PLUGIN_KEY = "pluginKey";
	String OWN_TEAM_NOTIFICATIONS = "ownTeamNotifications";
	String ENEMY_TEAM_NOTIFICATIONS = "enemyTeamNotifications";
	String FIRST_PLACE_CHANGES = "firstPlaceChanges";
	String OVERLAY_FONT = "overlayFont";
	String OVERLAY_FONT_OVERRIDE = "overlayFontOverride";
	String OVERLAY_COLOR = "overlayColor";
	String OVERLAY_COLOR_OVERRIDE = "overlayColorOverride";

	@ConfigSection(
		name = "Event",
		description = "Backend connection and the plugin key.",
		position = 0
	)
	String eventSection = "event";

	@ConfigSection(
		name = "Submissions",
		description = "Proof image screenshots.",
		position = 1
	)
	String submissionsSection = "submissions";

	@ConfigSection(
		name = "Overlay",
		description = "Event code and UTC time overlay.",
		position = 2
	)
	String overlaySection = "overlay";

	@ConfigSection(
		name = "Notifications",
		description = "Chat notifications about what's happening during the event.",
		position = 3
	)
	String notificationsSection = "notifications";

	@ConfigItem(
		keyName = CONNECT,
		name = "Connect to nylocas.com",
		description = "Allow the client to communicate with the nylocas.com backend to retrieve event information and notify other players in the event about your drops.<br><br>This must be enabled for anything to work!",
		warning = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers. The server is the nylocas.com backend.",
		position = 0,
		section = eventSection
	)
	default boolean connect()
	{
		return false;
	}

	@ConfigItem(
		keyName = "autoConnect",
		name = "Auto-connect upon login",
		description = "Upon logging in, connect to the event automatically.",
		position = 1,
		section = eventSection
	)
	default boolean autoConnect()
	{
		return false;
	}

	@ConfigItem(
		keyName = PLUGIN_KEY,
		name = "Key",
		description = "Key used to connect to an event.",
		secret = true,
		position = 2,
		section = eventSection
	)
	default String pluginKey()
	{
		return "";
	}

	@ConfigItem(
		keyName = "submitProofs",
		name = "Auto submit",
		description = "Automatically send a screenshot of your client whenever you receive a drop for an event tile.<br><br>If the organizer has set a Discord webhook, the screenshot is also sent there.",
		warning = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers. The screenshot is sent to the nylocas.com backend and to Discord if the event organizer has configured a Discord webhook.",
		position = 0,
		section = submissionsSection
	)
	default boolean submitProofs()
	{
		return false;
	}

	@ConfigItem(
		keyName = "saveProofs",
		name = "Save locally",
		description = "Save proof screenshots<br><br>.runelite/plugin-data/nylocas-clan-events",
		position = 1,
		section = submissionsSection
	)
	default boolean saveProofs()
	{
		return false;
	}

	@ConfigItem(
		keyName = FIRST_PLACE_CHANGES,
		name = "First place changes",
		description = "Show a chat message when a team takes the lead, first place becomes tied, or a team wins the event.",
		position = 0,
		section = notificationsSection
	)
	default boolean firstPlaceChanges()
	{
		return false;
	}

	@ConfigItem(
		keyName = OWN_TEAM_NOTIFICATIONS,
		name = "Own team notifications",
		description = "Show a chat message when you or a teammate receive a drop, when your team's submission is approved, when a tile is completed, or when a submission is rejected or deleted.",
		position = 1,
		section = notificationsSection
	)
	default boolean ownTeamNotifications()
	{
		return false;
	}

	@ConfigItem(
		keyName = ENEMY_TEAM_NOTIFICATIONS,
		name = "Enemy team notifications",
		description = "Show a chat message when an enemy team receives a drop, when their submission is approved, when a tile is completed, or when a submission is rejected or deleted.",
		position = 2,
		section = notificationsSection
	)
	default boolean enemyTeamNotifications()
	{
		return false;
	}

	@ConfigItem(
		keyName = "dropColor",
		name = "Drop color",
		description = "Accent color for drops in chat notifications.",
		position = 3,
		section = notificationsSection
	)
	default Color dropColor()
	{
		return new Color(0x1D78A3);
	}

	@ConfigItem(
		keyName = "tileColor",
		name = "Tile color",
		description = "Accent color for tile names in chat notifications.",
		position = 4,
		section = notificationsSection
	)
	default Color tileColor()
	{
		return new Color(0x1D78A3);
	}

	@ConfigItem(
		keyName = "playerColor",
		name = "Player color",
		description = "Accent color for player names in chat notifications.",
		position = 5,
		section = notificationsSection
	)
	default Color playerColor()
	{
		return new Color(0x1D78A3);
	}

	@ConfigItem(
		keyName = "rejectionColor",
		name = "Rejection color",
		description = "Accent color for rejection reasons in chat notifications.",
		position = 6,
		section = notificationsSection
	)
	default Color rejectionColor()
	{
		return new Color(0xB60B0B);
	}

	@ConfigItem(
		keyName = "ownTeamColor",
		name = "Own team color",
		description = "Accent color for your team name in chat notifications.",
		position = 7,
		section = notificationsSection
	)
	default Color ownTeamColor()
	{
		return new Color(0x208320);
	}

	@ConfigItem(
		keyName = "enemyTeamColor",
		name = "Enemy team color",
		description = "Accent color for enemy team names in chat notifications.",
		position = 8,
		section = notificationsSection
	)
	default Color enemyTeamColor()
	{
		return new Color(0xB60B0B);
	}

	@ConfigItem(
		keyName = "displayOverlay",
		name = "Display overlay",
		description = "Show the event overlay on the game screen while connected to an ongoing event.",
		position = 0,
		section = overlaySection
	)
	default boolean displayOverlay()
	{
		return false;
	}

	@ConfigItem(
		keyName = OVERLAY_FONT,
		name = "Overlay font",
		description = "Font used for the event code and UTC time. Follows RuneLite's Interface font until you change this.",
		position = 1,
		section = overlaySection
	)
	default FontType overlayFont()
	{
		return OverlayFont.interfaceFont();
	}

	@ConfigItem(
		keyName = OVERLAY_FONT_OVERRIDE,
		name = "Override font",
		description = "Use the plugin overlay font instead of RuneLite's Interface font.",
		hidden = true
	)
	default boolean overlayFontOverride()
	{
		return false;
	}

	@Alpha
	@ConfigItem(
		keyName = OVERLAY_COLOR,
		name = "Overlay color",
		description = "Background color of the event overlay. Follows RuneLite's Overlay color until you change this.",
		position = 2,
		section = overlaySection
	)
	default Color overlayColor()
	{
		return OverlayColor.clientColor();
	}

	@ConfigItem(
		keyName = OVERLAY_COLOR_OVERRIDE,
		name = "Override overlay color",
		description = "Use the plugin overlay color instead of RuneLite's Overlay color.",
		hidden = true
	)
	default boolean overlayColorOverride()
	{
		return false;
	}

	@ConfigItem(
		keyName = "codeColor",
		name = "Code color",
		description = "Color of the event code.",
		position = 3,
		section = overlaySection
	)
	default Color codeColor()
	{
		return Color.GREEN;
	}

	@ConfigItem(
		keyName = "timeColor",
		name = "Time color",
		description = "Color of the UTC time.",
		position = 4,
		section = overlaySection
	)
	default Color timeColor()
	{
		return Color.WHITE;
	}
}
