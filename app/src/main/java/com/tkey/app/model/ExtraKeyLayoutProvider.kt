package com.tkey.app.model

import android.view.KeyEvent

/**
 * Provides Termux-style Extra Keys row definitions for each preset.
 */
object ExtraKeyLayoutProvider {

    fun rowsFor(preset: ExtraKeyPreset): List<List<ExtraKeySpec>> = when (preset) {
        ExtraKeyPreset.TERMUX_STANDARD -> listOf(
            listOf(
                key("esc", "ESC", KeyEvent.KEYCODE_ESCAPE, sub = "~", longPress = text("~")),
                textKey("slash", "/", sub = "\\", longPress = text("\\")),
                textKey("dash", "-", sub = "_", longPress = text("_")),
                key("home", "HOME", KeyEvent.KEYCODE_MOVE_HOME, sub = "PGUP", longPress = keyAction(KeyEvent.KEYCODE_PAGE_UP)),
                key("up", "↑", KeyEvent.KEYCODE_DPAD_UP, repeatable = true),
                key("end", "END", KeyEvent.KEYCODE_MOVE_END, sub = "PGDN", longPress = keyAction(KeyEvent.KEYCODE_PAGE_DOWN)),
                ctrlCombo("ctrl_c", "^C", KeyEvent.KEYCODE_C, sub = "^D", longPress = comboAction(KeyEvent.KEYCODE_D, "^D")),
                key("del", "DEL", KeyEvent.KEYCODE_FORWARD_DEL, repeatable = true),
                ctrlCombo("ctrl_d", "^D", KeyEvent.KEYCODE_D),
                ctrlCombo("ctrl_z", "^Z", KeyEvent.KEYCODE_Z),
                ctrlCombo("ctrl_a", "^A", KeyEvent.KEYCODE_A, sub = "^E", longPress = comboAction(KeyEvent.KEYCODE_E, "^E")),
                textKey("dollar", "$", sub = "#", longPress = text("#")),
                textKey("amp", "&", sub = "*", longPress = text("*")),
                textKey("dquote", "\"", sub = "!", longPress = text("!")),
                textKey("colon", ":", sub = ";", longPress = text(";")),
                textKey("lbrace", "{"),
                textKey("rbrace", "}"),
                textKey("lbracket", "["),
                textKey("rbracket", "]"),
                key("pgup", "PGUP", KeyEvent.KEYCODE_PAGE_UP),
            ),
            listOf(
                key("tab", "TAB", KeyEvent.KEYCODE_TAB, charFallback = "\t", sub = "`", longPress = text("`")),
                modKey("ctrl", "CTRL", ModifierKey.CTRL),
                modKey("alt", "ALT", ModifierKey.ALT),
                key("left", "←", KeyEvent.KEYCODE_DPAD_LEFT, repeatable = true),
                key("down", "↓", KeyEvent.KEYCODE_DPAD_DOWN, repeatable = true),
                key("right", "→", KeyEvent.KEYCODE_DPAD_RIGHT, repeatable = true),
                textKey("pipe", "|", sub = "&", longPress = text("&")),
                textKey("tilde", "~", sub = "`", longPress = text("`")),
                ctrlCombo("ctrl_l", "^L", KeyEvent.KEYCODE_L),
                ctrlCombo("ctrl_r", "^R", KeyEvent.KEYCODE_R),
                ctrlCombo("ctrl_w", "^W", KeyEvent.KEYCODE_W, sub = "^U", longPress = comboAction(KeyEvent.KEYCODE_U, "^U")),
                textKey("equals", "=", sub = "+", longPress = text("+")),
                textKey("backslash", "\\", sub = "?", longPress = text("?")),
                textKey("squote", "'", sub = "%", longPress = text("%")),
                textKey("underscore", "_", sub = "@", longPress = text("@")),
                textKey("lparen", "("),
                textKey("rparen", ")"),
                textKey("lt", "<"),
                textKey("gt", ">"),
                key("pgdn", "PGDN", KeyEvent.KEYCODE_PAGE_DOWN),
            ),
        )

        ExtraKeyPreset.COMPACT_ONE_ROW -> listOf(
            listOf(
                key("esc", "ESC", KeyEvent.KEYCODE_ESCAPE, sub = "~", longPress = text("~")),
                key("tab", "TAB", KeyEvent.KEYCODE_TAB, charFallback = "\t", sub = "`", longPress = text("`")),
                modKey("ctrl", "CTRL", ModifierKey.CTRL),
                modKey("alt", "ALT", ModifierKey.ALT),
                key("left", "←", KeyEvent.KEYCODE_DPAD_LEFT, repeatable = true, sub = "HM", longPress = keyAction(KeyEvent.KEYCODE_MOVE_HOME)),
                key("down", "↓", KeyEvent.KEYCODE_DPAD_DOWN, repeatable = true),
                key("up", "↑", KeyEvent.KEYCODE_DPAD_UP, repeatable = true),
                key("right", "→", KeyEvent.KEYCODE_DPAD_RIGHT, repeatable = true, sub = "END", longPress = keyAction(KeyEvent.KEYCODE_MOVE_END)),
                textKey("slash", "/", sub = "\\", longPress = text("\\")),
                textKey("dash", "-", sub = "_", longPress = text("_")),
                ctrlCombo("ctrl_c", "^C", KeyEvent.KEYCODE_C),
                textKey("pipe", "|", sub = "&", longPress = text("&")),
                key("del", "DEL", KeyEvent.KEYCODE_FORWARD_DEL, repeatable = true),
                textKey("tilde", "~", sub = "`", longPress = text("`")),
                ctrlCombo("ctrl_d", "^D", KeyEvent.KEYCODE_D),
                ctrlCombo("ctrl_l", "^L", KeyEvent.KEYCODE_L),
                ctrlCombo("ctrl_r", "^R", KeyEvent.KEYCODE_R),
                ctrlCombo("ctrl_z", "^Z", KeyEvent.KEYCODE_Z),
                textKey("dollar", "$", sub = "#", longPress = text("#")),
                textKey("equals", "=", sub = "+", longPress = text("+")),
                textKey("dquote", "\"", sub = "'", longPress = text("'")),
                textKey("colon", ":", sub = ";", longPress = text(";")),
                textKey("lbrace", "{", sub = "(", longPress = text("(")),
                textKey("rbrace", "}", sub = ")", longPress = text(")")),
                textKey("lbracket", "[", sub = "<", longPress = text("<")),
                textKey("rbracket", "]", sub = ">", longPress = text(">")),
            ),
        )

        ExtraKeyPreset.CODER_SYMBOLS -> listOf(
            listOf(
                key("esc", "ESC", KeyEvent.KEYCODE_ESCAPE),
                textKey("lbrace", "{", sub = "(", longPress = text("(")),
                textKey("rbrace", "}", sub = ")", longPress = text(")")),
                textKey("lbracket", "[", sub = "<", longPress = text("<")),
                textKey("rbracket", "]", sub = ">", longPress = text(">")),
                textKey("pipe", "|", sub = "&", longPress = text("&")),
                textKey("dollar", "$", sub = "=", longPress = text("=")),
                textKey("lparen", "("),
                textKey("rparen", ")"),
                textKey("lt", "<"),
                textKey("gt", ">"),
                textKey("amp", "&"),
                textKey("equals", "="),
                key("home", "HOME", KeyEvent.KEYCODE_MOVE_HOME),
                key("up", "↑", KeyEvent.KEYCODE_DPAD_UP, repeatable = true),
                key("end", "END", KeyEvent.KEYCODE_MOVE_END),
            ),
            listOf(
                key("tab", "TAB", KeyEvent.KEYCODE_TAB, charFallback = "\t"),
                modKey("ctrl", "CTRL", ModifierKey.CTRL),
                modKey("alt", "ALT", ModifierKey.ALT),
                textKey("tilde", "~", sub = "`", longPress = text("`")),
                textKey("slash", "/", sub = "\\", longPress = text("\\")),
                textKey("dash", "-", sub = "_", longPress = text("_")),
                key("del", "DEL", KeyEvent.KEYCODE_FORWARD_DEL, repeatable = true, sub = "BS", longPress = keyAction(KeyEvent.KEYCODE_DEL)),
                textKey("backtick", "`"),
                textKey("backslash", "\\"),
                textKey("underscore", "_"),
                ctrlCombo("ctrl_c", "^C", KeyEvent.KEYCODE_C),
                ctrlCombo("ctrl_d", "^D", KeyEvent.KEYCODE_D),
                ctrlCombo("ctrl_z", "^Z", KeyEvent.KEYCODE_Z),
                key("left", "←", KeyEvent.KEYCODE_DPAD_LEFT, repeatable = true),
                key("down", "↓", KeyEvent.KEYCODE_DPAD_DOWN, repeatable = true),
                key("right", "→", KeyEvent.KEYCODE_DPAD_RIGHT, repeatable = true),
            ),
        )

        ExtraKeyPreset.CTRL_SHORTCUTS -> listOf(
            listOf(
                key("esc", "ESC", KeyEvent.KEYCODE_ESCAPE),
                ctrlCombo("ctrl_c", "^C", KeyEvent.KEYCODE_C),
                ctrlCombo("ctrl_d", "^D", KeyEvent.KEYCODE_D),
                ctrlCombo("ctrl_z", "^Z", KeyEvent.KEYCODE_Z),
                ctrlCombo("ctrl_l", "^L", KeyEvent.KEYCODE_L),
                ctrlCombo("ctrl_a", "^A", KeyEvent.KEYCODE_A),
                ctrlCombo("ctrl_v", "^V", KeyEvent.KEYCODE_V),
                textKey("slash", "/", sub = "\\", longPress = text("\\")),
                textKey("dash", "-", sub = "_", longPress = text("_")),
                textKey("lbrace", "{", sub = "(", longPress = text("(")),
                textKey("rbrace", "}", sub = ")", longPress = text(")")),
                textKey("pipe", "|", sub = "&", longPress = text("&")),
                key("home", "HOME", KeyEvent.KEYCODE_MOVE_HOME),
                key("pgup", "PGUP", KeyEvent.KEYCODE_PAGE_UP),
            ),
            listOf(
                key("tab", "TAB", KeyEvent.KEYCODE_TAB, charFallback = "\t"),
                modKey("ctrl", "CTRL", ModifierKey.CTRL),
                modKey("alt", "ALT", ModifierKey.ALT),
                key("left", "←", KeyEvent.KEYCODE_DPAD_LEFT, repeatable = true),
                key("down", "↓", KeyEvent.KEYCODE_DPAD_DOWN, repeatable = true),
                key("up", "↑", KeyEvent.KEYCODE_DPAD_UP, repeatable = true),
                key("right", "→", KeyEvent.KEYCODE_DPAD_RIGHT, repeatable = true),
                textKey("tilde", "~", sub = "`", longPress = text("`")),
                textKey("dollar", "$", sub = "=", longPress = text("=")),
                textKey("lbracket", "[", sub = "<", longPress = text("<")),
                textKey("rbracket", "]", sub = ">", longPress = text(">")),
                key("del", "DEL", KeyEvent.KEYCODE_FORWARD_DEL, repeatable = true),
                key("end", "END", KeyEvent.KEYCODE_MOVE_END),
                key("pgdn", "PGDN", KeyEvent.KEYCODE_PAGE_DOWN),
            ),
        )
    }

    private fun text(value: String) = ExtraKeyAction.Text(value)

    private fun keyAction(code: Int, charFallback: String? = null) =
        ExtraKeyAction.KeyCode(code, charFallback)

    private fun key(
        id: String,
        label: String,
        code: Int,
        charFallback: String? = null,
        sub: String? = null,
        longPress: ExtraKeyAction? = null,
        repeatable: Boolean = false,
    ) = ExtraKeySpec(
        id = id,
        label = label,
        action = ExtraKeyAction.KeyCode(code, charFallback),
        subLabel = sub,
        longPressAction = longPress,
        repeatable = repeatable,
    )

    private fun textKey(
        id: String,
        value: String,
        sub: String? = null,
        longPress: ExtraKeyAction? = null,
    ) = ExtraKeySpec(
        id = id,
        label = value,
        action = ExtraKeyAction.Text(value),
        subLabel = sub,
        longPressAction = longPress,
    )

    private fun modKey(
        id: String,
        label: String,
        modifier: ModifierKey,
    ) = ExtraKeySpec(
        id = id,
        label = label,
        action = ExtraKeyAction.Modifier(modifier),
    )

    private fun comboAction(keyCode: Int, label: String) = ExtraKeyAction.Combo(
        keyCode = keyCode,
        metaState = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON,
        label = label,
    )

    private fun ctrlCombo(
        id: String,
        label: String,
        keyCode: Int,
        sub: String? = null,
        longPress: ExtraKeyAction? = null,
    ) = ExtraKeySpec(
        id = id,
        label = label,
        action = comboAction(keyCode, label),
        subLabel = sub,
        longPressAction = longPress,
    )
}
