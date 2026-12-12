# Nijatva Calculator

`com.nijatva.calc` · Kotlin · Jetpack Compose · Material 3 · minSdk 26 · **no permissions at all**

A calculator that does the whole sum, not one keypress at a time. You type the
expression — brackets, powers, functions — and the answer updates under it as you go.
Everything is offline, nothing leaves the device, and the app declares no permissions,
not even `INTERNET`.

```
┌─────────────────────────────┐
│ Nijatva   History DEG fx ⚙   │
│                         ⌫   │
│       200 + 10% × (3 − 1)   │
│                       440   │
├─────────────────────────────┤
│  AC   ( )    %      ÷       │
│  7    8      9      ×       │
│  4    5      6      −       │
│  1    2      3      +       │
│  ±    0      .      =       │
└─────────────────────────────┘
```

## What it does

**The sum is an expression, not a sequence of keypresses.** Precedence, brackets,
implicit multiplication (`2π`, `3(4+5)`), right-associative powers (`2^3^2 = 512`),
unary minus binding looser than `^` (`-2^2 = -4`). A live preview shows the answer
while you type; `=` commits it to the history.

**Decimal arithmetic that does not drift.** The engine works in `BigDecimal` at 34
significant digits, so `0.1 + 0.2` is `0.3` and `1/3 × 3` is `1`, not
`0.30000000000000004`. Doubles are used only where a double is all the precision there
is (fractional powers, the trig functions).

**Percent that behaves like a calculator.** `200 + 10%` is `220` — ten percent *of the
left side*. `200 × 10%` is `20`. `50%` on its own is `0.5`.

**Scientific keys.** `sin cos tan` and their inverses, `ln log`, `eˣ 10ˣ`, `√ ∛`, `x^y`,
`x!`, `|x|`, `1/x`, `π`, `e`, and a `2nd` key that swaps the first six for their
inverses. Degrees or radians, one tap apart.

**Memory and ANS.** `MC MR M+ M− MS` in the scientific pad, `ANS` to drop the last
answer back into the sum. Memory survives a restart.

**History that is worth keeping.** The last 200 calculations, saved on the device, tap
one to put it back on screen and edit it. Delete one or clear all.

**Numbers written the way you read them.** Grouping off, international
(`1,234,567.89`) or Indian (`12,34,567.89` — lakh and crore). Up to 12 decimal places,
trailing zeros dropped, and scientific notation (`1.5E13`) once a number no longer fits.

**The suite's own look.** Four surfaces (System, Dark, Light, pure Black for OLED) and
three accents (Green, Saffron, Indigo) come from the shared Appearance screen in
`nijatva-core`, so the calculator matches the rest of Nijatva and re-tints the keypad
when you change the accent. The Developer card is the same card every Nijatva app
shows.

**Small things.** Haptic tick on every key (no `VIBRATE` permission — it goes through
`performHapticFeedback`). Keep screen on while you work. Long-press the answer to copy
it. Long-press ⌫ to wipe the entry. Two panes in landscape. Nothing to sign in to.

## Where it sits in the suite

| Repository | What this app takes from it |
| --- | --- |
| `nijatva-core` | The signature kit: the shared Appearance and Developer screens, and the one theme store every app reads |
| `nijatva-design` | The launcher icon — `icons/calc/`, the indigo tile with the white calculator glyph, vectors only, plus the Android 13 monochrome layer |
| `no-gms-check` | The Gradle guard that fails the build if Play Services or Firebase reaches any classpath, directly or transitively |
| `nijatva-suite` | The app index the store client reads. It takes a **signed release** with a version tag; a debug APK is refused by name |

minSdk is 26 for the same reason the rest of the suite is: adaptive icons arrive with
API 26, so the shared icon set needs no PNG fallbacks at five densities.

## Build

The Appearance and Developer screens come from the shared kit in **nijatva-core**, so
publish it once:

```sh
# in a clone of nijatva-core, next to this repository
./gradlew :signature:publishToMavenLocal
```

Then:

```sh
./gradlew :app:assembleDebug          # APK in app/build/outputs/apk/debug/
./gradlew :app:testDebugUnitTest      # 22 engine and formatting tests
./gradlew :app:checkNoGms             # no Play Services, no Firebase
```

Needs JDK 17 and the Android SDK for API 35 (`compileSdk 35`, `minSdk 26`), plus the
suite checked out side by side — `../nijatva-core` for the signature kit and
`../no-gms-check` for the guard. Without the second, the guard is skipped rather than
the build failing on a missing directory.

**Release signing.** The suite key is never in a repository. `assembleRelease` reads it
from the environment and stays unsigned when it is absent:

```sh
NIJATVA_KEYSTORE=/path/to/nijatva-release.jks \
NIJATVA_KEYSTORE_PASSWORD=... NIJATVA_KEY_ALIAS=... NIJATVA_KEY_PASSWORD=... \
./gradlew :app:assembleRelease
```

That is deliberate: an APK signed with the committed debug key must not end up in a
release, because the index records a signer per app for good.

If you would rather not publish the kit at all, either drop `signature-release.aar` into
`app/libs/` and swap the dependency for
`implementation(files("libs/signature-release.aar"))`, or use a composite build with
`includeBuild("../nijatva-core")`.

## How it is put together

```
app/src/main/java/com/nijatva/calc/
├── MainActivity.kt              one activity, Compose host, theme refresh on resume
├── CalcViewModel.kt             what the screen shows and the rules for editing it
├── Prefs.kt                     one SharedPreferences file, nothing else stored
├── History.kt                   history entries and their JSON
├── engine/
│   ├── Engine.kt                tokeniser + recursive-descent parser + BigDecimal maths
│   └── Fmt.kt                   grouping, trailing zeros, scientific notation
└── ui/
    ├── Theme.kt                 Material 3 colours read from SignatureTheme
    ├── CalcScreen.kt            display, top bar, portrait and landscape layouts
    ├── Keypad.kt                keys as data, one button composable
    └── Sheets.kt                history sheet and settings sheet
app/src/test/java/com/nijatva/calc/engine/   22 tests, plain JVM, no emulator
app/src/main/res/drawable/ic_launcher_*.xml  the suite icon, from nijatva-design
```

The engine is plain Kotlin with no Android imports, which is why the unit tests exercise
exactly the code that ships. The grammar, in binding order:

```
expr    := term (('+' | '-') term)*
term    := unary (('*' | '/') unary | implicit-multiplication)*
unary   := ('-' | '+') unary | power
power   := postfix ('^' unary)?        // right-associative
postfix := primary ('!' | '%')*
primary := number | constant | '(' expr ')' | function argument
```

Theme and accent are deliberately **not** stored here: they live in the suite store that
the shared Appearance screen writes, so there is one copy of the choice, not two.

## Not in this version

Programmer mode (hex/bin/oct, bitwise), a unit and currency converter, a notepad-style
sheet with variables, and a widget. See NOTES.md for what each would take.

## Licence

MIT. See LICENSE.

## Licence

Nijatva is free software: you can redistribute it and/or modify it under the terms of the
GNU General Public License as published by the Free Software Foundation, either version 3 of
the License, or (at your option) any later version.

It is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
[LICENSE](LICENSE) file for the full text.
