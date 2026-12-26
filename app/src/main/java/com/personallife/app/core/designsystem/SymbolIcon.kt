package com.personallife.app.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.personallife.app.R

/** Codepoints from the Material Symbols Rounded subset embedded in the final V3 HTML. */
enum class Symbol(val codePoint: Int) {
    ADD(0xE145),
    ARROW_BACK(0xE5C4),
    ARROW_DOWNWARD(0xE5DB),
    ARROW_OUTWARD(0xF8CE),
    ARROW_UPWARD(0xE5D8),
    AUTO_STORIES(0xE666),
    BACKSPACE(0xE14A),
    BACKUP(0xE864),
    BATTERY_SAVER(0xEFDE),
    CALENDAR_MONTH(0xEBCC),
    CANCEL(0xE888),
    CHAT_BUBBLE(0xE0CB),
    CHECK(0xE668),
    LOCK(0xE897),
    UPLOAD(0xF09B),
    DOWNLOAD(0xF090),
    CHECK_BOX(0xE9DE),
    CHECK_CIRCLE(0xF0BE),
    CHECKLIST(0xE6B1),
    CHEVRON_LEFT(0xE5CB),
    CHEVRON_RIGHT(0xE5CC),
    CIRCLE(0xEF4A),
    CLOSE(0xE5CD),
    CLOUD_DONE(0xE2BF),
    CONTRAST(0xEB37),
    DARK_MODE(0xE51C),
    DELETE(0xE92E),
    DIRECTIONS_WALK(0xE536),
    DO_NOT_DISTURB_ON(0xF08F),
    DONE_ALL(0xE877),
    DRAG_HANDLE(0xE25D),
    EDIT(0xF097),
    EDIT_SQUARE(0xF88D),
    EXPAND_LESS(0xE5CE),
    EXPAND_MORE(0xE5CF),
    FILTER_ALT(0xEF4F),
    FLAG(0xF0C6),
    FOOTPRINT(0xF87D),
    FORMAT_BOLD(0xE238),
    FORMAT_H1(0xF85D),
    FORMAT_LIST_BULLETED(0xE241),
    FORUM(0xE8AF),
    FULLSCREEN(0xE5D0),
    FULLSCREEN_EXIT(0xE5D1),
    GRID_VIEW(0xE9B0),
    HOME(0xE9B2),
    IMAGE(0xE3F4),
    INFO(0xE88E),
    KEYBOARD_ARROW_DOWN(0xE313),
    KEYBOARD_HIDE(0xE31A),
    LANGUAGE(0xEA07),
    LAYERS(0xE53B),
    LIGHT_MODE(0xE518),
    LOCAL_CAFE(0xEB44),
    LOCAL_FIRE_DEPARTMENT(0xEF55),
    LOCATION_OFF(0xE0C7),
    LOCATION_ON(0xF1DB),
    MONITOR_HEART(0xEAA2),
    MORE_HORIZ(0xE5D3),
    NOTIFICATIONS(0xE7F5),
    PALETTE(0xE40A),
    PARK(0xEA63),
    PERSON(0xF0D3),
    PHOTO_CAMERA(0xE412),
    PHOTO_LIBRARY(0xE413),
    PUSH_PIN(0xF10D),
    RADIO_BUTTON_CHECKED(0xE837),
    RADIO_BUTTON_UNCHECKED(0xE836),
    REMOVE(0xE15B),
    REPEAT(0xE040),
    RESTART_ALT(0xF053),
    ROUTE(0xEACD),
    SCHEDULE(0xEFD6),
    SEARCH(0xEF7A),
    SETTINGS(0xE8B8),
    SHIFT(0xE5F2),
    SHOPPING_BAG(0xF1CC),
    SIGNAL_CELLULAR_ALT(0xE202),
    SMARTPHONE(0xE7BA),
    SPORTS_ESPORTS(0xEA28),
    STAR(0xF09A),
    SUNNY(0xE81A),
    TASK_ALT(0xE2E6),
    TIMER(0xE425),
    TRAIN(0xE570),
    TUNE(0xE429),
    VERIFIED_USER(0xF013),
    VISIBILITY(0xE8F4),
    WARNING(0xF083),
    WATER_DROP(0xE798),
    WB_TWILIGHT(0xE1C6),
    WIFI(0xE63E),
}

private val outlinedSymbols = FontFamily(Font(R.font.symbols_rounded))
private val filledSymbols = FontFamily(Font(R.font.symbols_rounded_filled))

@Composable
fun SymbolIcon(
    symbol: Symbol,
    modifier: Modifier = Modifier,
    description: String? = null,
    tint: Color = LocalContentColor.current,
    size: Dp = Spacing.icon,
    filled: Boolean = false,
) {
    val fontSize = with(LocalDensity.current) { size.toSp() }
    Box(
        modifier.size(size).clearAndSetSemantics {
            if (description != null) contentDescription = description
        },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            symbol.codePoint.toChar().toString(),
            modifier = Modifier.offset(y = (-1).dp),
            color = tint,
            style = TextStyle(
                fontFamily = if (filled) filledSymbols else outlinedSymbols,
                fontSize = fontSize,
                lineHeight = fontSize,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            maxLines = 1,
        )
    }
}
