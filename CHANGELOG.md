# Changelog

## 1.0.1 — suite wiring

- Launcher icon is now the shared one from `nijatva-design` (`icons/calc/`): indigo tile,
  white calculator glyph, vectors only, with the Android 13 monochrome layer. The five
  PNG densities are gone.
- `minSdk` 24 → 26, matching the suite, which is what lets the icon be vectors only.
- The build runs `in.nijatva.no-gms-check`: Play Services or Firebase anywhere on the
  classpath, transitively included, fails the build.
- Release builds take the signing key from the environment (`NIJATVA_KEYSTORE`,
  `NIJATVA_KEYSTORE_PASSWORD`, `NIJATVA_KEY_ALIAS`, `NIJATVA_KEY_PASSWORD`) and stay
  unsigned without it, so a debug-signed APK can never be published by accident.
- CI (`.github/workflows/build.yml`): tests, debug APK, signature check, and a check
  that the APK declares zero permissions.

## 1.0.0 — first release

The first Nijatva Calculator: `com.nijatva.calc`, Kotlin, Jetpack Compose, Material 3,
and no permissions at all.

- Expression engine in BigDecimal (34 significant digits): precedence, brackets,
  implicit multiplication, right-associative powers, unary minus, live preview.
- Percent with calculator semantics: `200 + 10% = 220`, `200 × 10% = 20`.
- Scientific pad with a `2nd` key: sin/cos/tan and inverses, ln/log, e^x, 10^x, √, ∛,
  x^y, x!, |x|, 1/x, π, e. Degrees or radians.
- Memory (MC/MR/M+/M−/MS) and ANS, both surviving a restart.
- History: last 200 calculations, tap to reuse, delete one, clear all.
- Number formatting: grouping off / international / Indian (lakh, crore), 0–12 decimal
  places, scientific notation past 1E12.
- Suite themes from the shared Appearance screen: System, Dark, Light, Black; Green,
  Saffron, Indigo accents. Developer card from the same kit.
- Haptic feedback without the VIBRATE permission, keep-screen-on, long-press to copy,
  portrait and landscape layouts.
- 22 JVM unit tests over the engine and the formatter.
