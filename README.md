# TKey

A lightweight **Termux Extra Keys overlay** for Android that floats directly on top of **Gboard** (or any other keyboard) and works everywhere—without replacing your keyboard.

## How It Works

- Uses an Android `AccessibilityService` with `TYPE_ACCESSIBILITY_OVERLAY` so the Extra Keys bar renders cleanly above Gboard / any active IME.
- Automatically tracks `AccessibilityWindowInfo.TYPE_INPUT_METHOD` bounds to snap flush to the top edge of Gboard when it opens, and auto-hides when it closes.
- Injects keys, navigation, and shortcuts via:
  1. **Accessibility Node APIs** (zero root required): splices symbols (`/`, `-`, `~`, `|`, `{`, `}`, etc.), moves cursor (`←`, `↓`, `↑`, `→`, `HOME`, `END`, `PGUP`, `PGDN`), and handles `Ctrl+A/C/X/V/D/Z/L` & `Ctrl+←/→`.
  2. **Optional Root (`su`) KeyEvent fallback**: sends hardware-level `input keyevent` / `input keycombination` when available.

## Presets

- **Termux Standard (2 Rows)**: `ESC`, `/`, `-`, `HOME`, `↑`, `END`, `PGUP` / `TAB`, `CTRL`, `ALT`, `←`, `↓`, `→`, `PGDN` (with Termux-style long-press alternates `~`, `\`, `_`, `DEL`, `BKSP`, `|`, `` ` ``, `&`).
- **Compact (1 Row)**: `ESC`, `TAB`, `CTRL`, `ALT`, `←`, `↓`, `↑`, `→`, `/`, `-`.
- **Coder Symbols (2 Rows)**: `{ } [ ] ( ) < > | & $ = ~ / - _ DEL`.
- **Ctrl Shortcuts (2 Rows)**: `^C`, `^D`, `^Z`, `^L`, `^A`, `^V` + navigation.

## Building

Open in Android Studio or build with Gradle (Android SDK 35):

```bash
gradle testDebugUnitTest
gradle assembleDebug
```
