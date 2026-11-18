# Notes

What was found while building this, what to fix elsewhere, and what a next version
could add.

## What to fix in nijatva-core

Two things in `nijatva-core` came up during this build. Neither breaks anything today,
but both cost someone time later.

### 1. The signature manifest has no `uses-sdk`, so every app inherits three permissions

`signature/src/main/AndroidManifest.xml` declares no `<uses-sdk>`. The manifest merger
reads a missing `targetSdkVersion` as "targetSdk < 4" and **silently adds**
`READ_PHONE_STATE`, `READ_EXTERNAL_STORAGE` and `WRITE_EXTERNAL_STORAGE` to the app that
depends on the kit. This was confirmed in the merged manifest of this build:

```
uses-permission#android.permission.WRITE_EXTERNAL_STORAGE
IMPLIED from app/src/main/AndroidManifest.xml reason: com.nijatva.signature has a targetSdkVersion < 4
uses-permission#android.permission.READ_PHONE_STATE
IMPLIED from app/src/main/AndroidManifest.xml reason: com.nijatva.signature has a targetSdkVersion < 4
```

For a suite whose whole claim is "no unnecessary permissions", that is worth fixing at
the source. One line in the library manifest:

```xml
<uses-sdk android:minSdkVersion="21" android:targetSdkVersion="34" />
```

This app works around it with `tools:node="remove"` on the three permissions (see
`app/src/main/AndroidManifest.xml`). Those three lines can be deleted once the kit
declares its SDK range. Apps that copy the signature sources instead of depending on the
module — File, Contacts, Dialer, Messages — are not affected.

### 2. Sandbox proxy settings are committed in `gradle.properties`

`nijatva-core/gradle.properties` currently ends with:

```
systemProp.http.proxyHost=egress-proxy.sandbox.internal
systemProp.http.proxyPort=3128
systemProp.https.proxyHost=egress-proxy.sandbox.internal
systemProp.https.proxyPort=3128
systemProp.http.nonProxyHosts=localhost|127.0.0.1
```

That is a build-machine detail. On any other machine those lines point Gradle's HTTP
client at a host that does not exist, and the first dependency resolution hangs. They
were removed in `core-update/gradle.properties` in this delivery.

### 3. `tools/apps.json` says Calculator has no repository

Updated in `core-update/`: Calculator now carries `"repo": "nijatva-calc"` and
`"package": "com.nijatva.calc"`, and `SignatureDevInfo.java` was regenerated from it
(9 → 10 apps with code, `Ca` added to `APP_CODES` in manifest order). Re-run
`python3 tools/generate_devinfo.py` in the core clone after the repository is pushed so
the repository count is read from GitHub rather than kept at its last known value.

## What else a calculator can do

The honest list, cheapest first. Each one is a feature the current code makes room for.

**Nearly free, because the engine already parses expressions**

- **Programmer mode** — hex, binary, octal, bitwise `and or xor not shl shr`, and the
  word size. The parser takes a mode flag and a radix-aware number token; the keypad
  changes with the mode. Half a day.
- **Fractions and mixed numbers** — show `22/7` next to `3.142857142857`. BigDecimal
  already keeps the exact division until formatting.
- **Copy the whole history as text** — one line per calculation, share sheet. An hour.

**A day or two each**

- **Unit converter** — length, mass, temperature, data, time, area, volume, speed.
  A table of exact factors; the same display and keypad chrome. The Windows Calculator
  is the reference for which units belong.
- **Currency converter** — needs a network call, which means the `INTERNET` permission
  and a source of rates. Worth doing as a **separate optional app** so this one can keep
  claiming zero permissions, which is the stronger promise.
- **Date calculator** — difference between two dates, add or subtract days. Pure
  `java.time`, no dependencies.
- **Notepad mode** — a sheet where each line is a sum, variables and totals at the
  bottom, Soulver or Numi style. The engine already evaluates a string, so this is
  mostly a list UI and a variable table.
- **A home-screen widget** — `Glance` (Compose for widgets) or a plain `RemoteViews`
  layout. Keypad widget and a 1×1 "last answer" widget.
- **Long-press a history row to copy** — small, but asked for often.

**Bigger**

- **Symbolic answers** — `√8` shown as `2√2`, exact π multiples. That is a computer
  algebra system, not an arithmetic engine; `symja` is the Java library to borrow.
- **Graphing** — a plot of `y = f(x)` over a range. Compose Canvas, a sampler and the
  existing parser; the work is in pinch-zoom and axis labelling.
- **A currency and crypto watchlist** — again network, again a separate app.
- **Tablet two-pane redesign** — the landscape layout here splits display and keypad;
  a tablet could show history permanently beside the keypad.

## What this version deliberately leaves out

- **No `INTERNET` permission, ever.** A converter that needs rates belongs in a
  different app.
- **No third-party maths library.** `BigDecimal` plus 300 lines of parser is smaller,
  auditable and enough. `libqalculate` and `symja` are the right answer if symbolic
  maths ever becomes the point.
- **No Room.** History is a JSON array in SharedPreferences; 200 entries do not need a
  database, and it keeps the APK small and the dependency list short.
- **No `ViewModel` for theme.** Theme and accent are read from the suite store; adding a
  second copy would be the bug the shared kit exists to prevent.
