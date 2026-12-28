package com.tkey.app.model

sealed class ExtraKeyAction {
    data class Text(val text: String) : ExtraKeyAction()
    data class KeyCode(val keyCode: Int, val charFallback: String? = null) : ExtraKeyAction()
    data class Modifier(val key: ModifierKey) : ExtraKeyAction()
    data class Combo(val keyCode: Int, val metaState: Int, val label: String) : ExtraKeyAction()
    data object CyclePreset : ExtraKeyAction()
}

data class ExtraKeySpec(
    val id: String,
    val label: String,
    val action: ExtraKeyAction,
    val subLabel: String? = null,
    val longPressAction: ExtraKeyAction? = null,
    val repeatable: Boolean = false,
    val weight: Float = 1f,
)

enum class ExtraKeyPreset(val displayName: String) {
    TERMUX_STANDARD("Termux Standard (2 Rows)"),
    COMPACT_ONE_ROW("Compact (1 Row)"),
    CODER_SYMBOLS("Coder Symbols (2 Rows)"),
    CTRL_SHORTCUTS("Ctrl Shortcuts (2 Rows)"),
    ;

    fun next(): ExtraKeyPreset {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}
