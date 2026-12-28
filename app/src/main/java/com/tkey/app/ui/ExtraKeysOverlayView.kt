package com.tkey.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.tkey.app.R
import com.tkey.app.model.ExtraKeyAction
import com.tkey.app.model.ExtraKeyPreset
import com.tkey.app.model.ExtraKeySpec
import com.tkey.app.model.ModifierState
import com.tkey.app.model.StickyState
import kotlin.math.abs

/**
 * Termux-style Extra Keys overlay view that renders rows of keys,
 * a compact side utility strip (drag, preset cycle, collapse), and a collapsed pill.
 */
@SuppressLint("ViewConstructor")
class ExtraKeysOverlayView(
    context: Context,
    private val onKeyTap: (ExtraKeySpec) -> Unit,
    private val onKeyLongPress: (ExtraKeySpec) -> Boolean,
    private val onKeyRepeat: (ExtraKeySpec) -> Unit,
    private val onCyclePreset: () -> Unit,
    private val onCollapseChanged: (Boolean) -> Unit,
    private val onDragYDelta: (Int) -> Unit,
    private val onDragFinished: () -> Unit,
) : FrameLayout(context) {

    private val handler = Handler(Looper.getMainLooper())
    private val keyViews = mutableListOf<KeyButtonView>()

    private var rows: List<List<ExtraKeySpec>> = emptyList()
    private var modifierState: ModifierState = ModifierState()
    private var rowHeightDp: Int = 38
    private var hapticEnabled: Boolean = true
    private var isCollapsed: Boolean = false

    private val barContainer: LinearLayout
    private val keysContainer: LinearLayout
    private val presetBadge: TextView
    private val collapsedPill: TextView

    init {
        barContainer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(ContextCompat.getColor(context, R.color.tkey_bar_bg))
            setPadding(dp(3), dp(3), dp(3), dp(3))
        }

        val utilityStrip = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(1), 0, dp(3), 0)
        }

        val dragHandle = TextView(context).apply {
            text = "⋮"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(context, R.color.tkey_key_subtext))
            layoutParams = LinearLayout.LayoutParams(dp(22), 0, 1f)
            setOnTouchListener(createDragTouchListener())
        }

        presetBadge = TextView(context).apply {
            text = "⇄"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(context, R.color.tkey_key_text))
            background = roundedBg(ContextCompat.getColor(context, R.color.tkey_key_bg), dpF(5))
            layoutParams = LinearLayout.LayoutParams(dp(22), 0, 1f).apply {
                topMargin = dp(2)
                bottomMargin = dp(2)
            }
            setOnClickListener {
                performTapHaptic()
                onCyclePreset()
            }
        }

        val collapseBtn = TextView(context).apply {
            text = "▾"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(context, R.color.tkey_key_subtext))
            layoutParams = LinearLayout.LayoutParams(dp(22), 0, 1f)
            setOnClickListener {
                performTapHaptic()
                setCollapsed(true)
            }
        }

        utilityStrip.addView(dragHandle)
        utilityStrip.addView(presetBadge)
        utilityStrip.addView(collapseBtn)

        keysContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }

        barContainer.addView(utilityStrip, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT))
        barContainer.addView(keysContainer)

        collapsedPill = TextView(context).apply {
            text = "TKey ▴"
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ContextCompat.getColor(context, R.color.tkey_on_primary))
            background = roundedBg(ContextCompat.getColor(context, R.color.tkey_primary), dpF(14))
            setPadding(dp(10), dp(5), dp(10), dp(5))
            visibility = View.GONE
            setOnClickListener {
                performTapHaptic()
                setCollapsed(false)
            }
        }

        addView(barContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(collapsedPill, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.END or Gravity.BOTTOM).apply {
            setMargins(dp(8), dp(4), dp(8), dp(4))
        })
    }

    fun updateLayout(
        newRows: List<List<ExtraKeySpec>>,
        preset: ExtraKeyPreset,
        rowHeightDp: Int,
        hapticEnabled: Boolean,
    ) {
        this.rows = newRows
        this.rowHeightDp = rowHeightDp
        this.hapticEnabled = hapticEnabled
        presetBadge.contentDescription = preset.displayName
        rebuildKeyGrid()
    }

    fun updateModifierState(state: ModifierState) {
        this.modifierState = state
        keyViews.forEach { it.refreshModifierVisual(state) }
    }

    fun setCollapsed(collapsed: Boolean) {
        isCollapsed = collapsed
        barContainer.visibility = if (collapsed) View.GONE else View.VISIBLE
        collapsedPill.visibility = if (collapsed) View.VISIBLE else View.GONE
        onCollapseChanged(collapsed)
    }

    private fun rebuildKeyGrid() {
        keysContainer.removeAllViews()
        keyViews.clear()

        val rowHeightPx = dp(rowHeightDp)
        val gapPx = dp(3)

        rows.forEachIndexed { rowIndex, row ->
            val rowLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LayoutParams.MATCH_PARENT,
                    rowHeightPx,
                ).apply {
                    if (rowIndex > 0) topMargin = gapPx
                }
            }

            row.forEachIndexed { colIndex, spec ->
                val keyView = KeyButtonView(spec).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, spec.weight).apply {
                        if (colIndex > 0) leftMargin = gapPx
                    }
                    refreshModifierVisual(modifierState)
                }
                keyViews.add(keyView)
                rowLayout.addView(keyView)
            }

            keysContainer.addView(rowLayout)
        }
    }

    private fun performTapHaptic() {
        if (hapticEnabled) {
            performHapticFeedback(
                HapticFeedbackConstants.KEYBOARD_TAP,
                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING,
            )
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createDragTouchListener(): OnTouchListener {
        var lastRawY = 0f
        var moved = false
        val slop = ViewConfiguration.get(context).scaledTouchSlop
        return OnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastRawY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dy = (lastRawY - event.rawY).toInt()
                    if (abs(dy) >= slop / 2 || moved) {
                        moved = true
                        lastRawY = event.rawY
                        onDragYDelta(dy)
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (moved) onDragFinished()
                    true
                }
                else -> false
            }
        }
    }

    private inner class KeyButtonView(
        private val spec: ExtraKeySpec,
    ) : FrameLayout(context) {

        private val mainLabel: TextView
        private val subLabelView: TextView?
        private var isPressedState = false
        private var longPressFired = false
        private var isRepeating = false

        private val longPressRunnable = Runnable {
            isPressedState = true
            if (spec.repeatable) {
                isRepeating = true
                longPressFired = true
                performTapHaptic()
                onKeyRepeat(spec)
                scheduleRepeat()
            } else if (onKeyLongPress(spec)) {
                longPressFired = true
                performTapHaptic()
            }
        }

        private val repeatRunnable: Runnable = object : Runnable {
            override fun run() {
                if (!isRepeating) return
                onKeyRepeat(spec)
                handler.postDelayed(this, REPEAT_INTERVAL_MS)
            }
        }

        init {
            mainLabel = TextView(context).apply {
                text = spec.label
                setTextSize(TypedValue.COMPLEX_UNIT_SP, if (spec.label.length > 2) 10.5f else 13f)
                typeface = Typeface.MONOSPACE
                gravity = Gravity.CENTER
                maxLines = 1
                includeFontPadding = false
            }
            addView(mainLabel, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

            subLabelView = spec.subLabel?.let { sub ->
                TextView(context).apply {
                    text = sub
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f)
                    typeface = Typeface.MONOSPACE
                    setTextColor(ContextCompat.getColor(context, R.color.tkey_key_subtext))
                    includeFontPadding = false
                    setPadding(0, dp(2), dp(4), 0)
                }.also { tv ->
                    addView(tv, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END))
                }
            }

            refreshModifierVisual(modifierState)
        }

        fun refreshModifierVisual(state: ModifierState) {
            val sticky = (spec.action as? ExtraKeyAction.Modifier)?.let { state.stateOf(it.key) }
                ?: StickyState.OFF

            val bgColor = when {
                sticky == StickyState.LOCKED -> ContextCompat.getColor(context, R.color.tkey_key_locked)
                sticky == StickyState.ARMED -> ContextCompat.getColor(context, R.color.tkey_key_armed)
                isPressedState -> ContextCompat.getColor(context, R.color.tkey_key_pressed)
                else -> ContextCompat.getColor(context, R.color.tkey_key_bg)
            }

            val textColor = when (sticky) {
                StickyState.ARMED, StickyState.LOCKED -> Color.WHITE
                StickyState.OFF -> ContextCompat.getColor(context, R.color.tkey_key_text)
            }

            background = roundedBg(bgColor, dpF(6))
            mainLabel.setTextColor(textColor)
            mainLabel.paint.isUnderlineText = (sticky == StickyState.LOCKED)
            mainLabel.typeface = if (sticky == StickyState.LOCKED) Typeface.DEFAULT_BOLD else Typeface.MONOSPACE
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    isPressedState = true
                    longPressFired = false
                    isRepeating = false
                    refreshModifierVisual(modifierState)
                    handler.postDelayed(longPressRunnable, LONG_PRESS_DELAY_MS)
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    cancelTimers()
                    isPressedState = false
                    refreshModifierVisual(modifierState)
                    if (!longPressFired) {
                        performTapHaptic()
                        onKeyTap(spec)
                    }
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    cancelTimers()
                    isPressedState = false
                    refreshModifierVisual(modifierState)
                    return true
                }
            }
            return super.onTouchEvent(event)
        }

        private fun scheduleRepeat() {
            handler.postDelayed(repeatRunnable, REPEAT_INTERVAL_MS)
        }

        private fun cancelTimers() {
            isRepeating = false
            handler.removeCallbacks(longPressRunnable)
            handler.removeCallbacks(repeatRunnable)
        }
    }

    private fun roundedBg(color: Int, radiusPx: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusPx
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    private fun dpF(value: Int): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics)

    companion object {
        private const val LONG_PRESS_DELAY_MS = 380L
        private const val REPEAT_INTERVAL_MS = 55L
    }
}
