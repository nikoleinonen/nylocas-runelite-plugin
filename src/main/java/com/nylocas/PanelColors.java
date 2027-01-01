package com.nylocas;

import java.awt.Color;

final class PanelColors
{
    static final Color BACKGROUND_COLOR = new Color(0x282828);
    static final Color SURFACE_COLOR = new Color(0x1e1e1e);
    static final Color BORDER_COLOR = new Color(0x171717);
    static final Color TEXT_COLOR = new Color(0xc6c6c6);
    static final Color MUTED_TEXT_COLOR = new Color(0x959595);
    static final Color GREEN_COLOR = new Color(0x25845C);
    static final Color YELLOW_COLOR = new Color(0xE9B949);
    static final Color RED_COLOR = new Color(0xD83D58);

    static final Color DEBUG_COLOR = new Color(0x00FF22);

    // Header
    static final Color HEADER_ROW_BACKGROUND = SURFACE_COLOR;
    static final Color HEADER_ROW_BORDER = BORDER_COLOR;
    static final Color HEADER_ROW_TITLE = TEXT_COLOR;

    // Team selector
    static final Color TEAM_SELECTOR_BACKGROUND = SURFACE_COLOR;
    static final Color TEAM_SELECTOR_BORDER = BORDER_COLOR;
    static final Color TEAM_SELECTOR_DROPDOWN_BACKGROUND = SURFACE_COLOR;
    static final Color TEAM_SELECTOR_DROPDOWN_BORDER = BORDER_COLOR;
    static final Color TEAM_DROPDOWN_HOVER = BACKGROUND_COLOR;
    static final Color OWN_TEAM_NAME = GREEN_COLOR;
    static final Color ENEMY_TEAM_NAME = RED_COLOR;

    // Team info
    static final Color TEAM_RANK_FIRST = new Color(0xe4c56a);
    static final Color TEAM_RANK_SECOND = new Color(0xc5c9d0);
    static final Color TEAM_RANK_THIRD = new Color(0xc4894a);
    static final Color TEAM_RANK_DEFAULT = TEXT_COLOR;
    static final Color TEAM_POINTS = TEXT_COLOR;

    // Board
    static final Color BOARD_TILE_INCOMPLETE_BACKGROUND = SURFACE_COLOR;
    static final Color BOARD_TILE_INCOMPLETE_BORDER = BORDER_COLOR;
    static final Color BOARD_TILE_COMPLETE_BACKGROUND = GREEN_COLOR;
    static final Color BOARD_TILE_COMPLETE_BORDER = BORDER_COLOR;
    static final Color BOARD_TILE_PARTIAL_BACKGROUND = YELLOW_COLOR;
    static final Color BOARD_TILE_PARTIAL_BORDER = BORDER_COLOR;
    static final Color BOARD_TILE_SELECTED_BORDER = TEXT_COLOR;
    static final Color STACK_COUNT_UNDER_100K = new Color(0xffff00);
    static final Color STACK_COUNT_FROM_100K = new Color(0xffffff);
    static final Color STACK_COUNT_FROM_10M = new Color(0x00ff80);
    static final Color STACK_COUNT_SHADOW = new Color(0x000000);

    // Board hints
    static final Color BOARD_SELECT_TILE = TEXT_COLOR;
    static final Color BOARD_REVEALED_IN = TEXT_COLOR;
    static final Color BOARD_COUNTDOWN = TEXT_COLOR;

    // Tile info
    static final Color TILE_NAME = TEXT_COLOR;
    static final Color TILE_POINTS = TEXT_COLOR;
    static final Color TILE_PROGRESS = TEXT_COLOR;
    static final Color TILE_ITEM_NAME = TEXT_COLOR;
    static final Color TILE_ITEM_CARD_BACKGROUND = SURFACE_COLOR;
    static final Color TILE_ITEM_CARD_BORDER = BORDER_COLOR;
    static final Color TILE_ITEM_COUNT_NONE = MUTED_TEXT_COLOR;
    static final Color TILE_ITEM_COUNT_APPROVED = GREEN_COLOR;
    static final Color TILE_ITEM_COUNT_PENDING = YELLOW_COLOR;
    static final Color TILE_TOOLTIP_TITLES = TEXT_COLOR;
    static final Color TILE_TOOLTIP_SOURCE_NAME = TEXT_COLOR;
    static final Color TILE_TOOLTIP_APPROVED_NAME = GREEN_COLOR;
    static final Color TILE_TOOLTIP_PENDING_NAME = YELLOW_COLOR;
    static final Color TILE_COMPLETE_STATUS = GREEN_COLOR;
    static final Color TILE_PARTIAL_STATUS = YELLOW_COLOR;
    static final Color TILE_INCOMPLETE_STATUS = MUTED_TEXT_COLOR;

    // Footer
    static final Color START_COUNTDOWN_LABEL = TEXT_COLOR;
    static final Color START_COUNTDOWN_TIME = TEXT_COLOR;
    static final Color SESSION_ROW_BACKGROUND = BACKGROUND_COLOR;
    static final Color SESSION_ROW_BORDER = BORDER_COLOR;
    static final Color SESSION_BUTTON_BACKGROUND = SURFACE_COLOR;
    static final Color SESSION_BUTTON_BORDER = BORDER_COLOR;
    static final Color SESSION_BUTTON_TEXT = TEXT_COLOR;
    static final Color SESSION_BUTTON_DISABLED_BACKGROUND = BACKGROUND_COLOR;
    static final Color SESSION_BUTTON_DISABLED_TEXT = MUTED_TEXT_COLOR;

    private PanelColors()
    {
    }
}
