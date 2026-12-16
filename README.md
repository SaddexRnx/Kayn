# Radar DZ

An Android app that shows what is happening in Algeria: possible fires, earthquakes, weather and sandstorms. Arabic, French and English.

Everything on the map comes from a real source with its real time. If no satellite has passed, the app says so. It never says "all clear".

## What it does

- **Fires** of the last 6, 12 or 24 hours, seen by NASA satellites. Red is under 6 hours old, orange under 12, yellow under 24.
- **Flares and factories** that glow almost every day are small grey dots, not fires.
- **Earthquakes** of the last 7 days, with magnitude, depth and what it usually feels like.
- **Weather** for the 69 wilayas, with signs for heat, wind, heavy rain, storms, snow, sand and fire weather.
- **Maps**: dark, streets, or NASA's photo of yesterday from space.
- **Alerts** for your wilaya, about every hour, also when the app is closed.
- **Reports**: 12 kinds, with a place and a photo. They stay on your phone and you send them to whoever you choose.
- **Near me**, **search** (69 wilayas, about 1,500 communes) and **emergency** numbers: Civil Protection 1021, Police 1548, Gendarmerie 1055.
- **Offline**: the last data and the map you have already seen stay available.

## What it can't do

Satellites pass a few times a day, and NASA publishes the data about three hours later. They can miss small fires and fires under cloud or smoke. A point is heat seen from space, not a confirmed fire. Weather signs are a forecast, not the official warnings. **Don't rely on this app for safety. If you see a fire, call 1021.**

## Build

You need JDK 17 and the Android SDK (Android Studio installs both).

```
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # tests
```

GitHub builds every pull request too. The APK is under **Actions → the run → Artifacts**.

### NASA key (optional)

Without a key, updating the fires takes about 10 MB. With a [free key](https://firms.modaps.eosdis.nasa.gov/api/map_key/) it takes a few KB. There are two ways to use it:

- In the app: **Settings → NASA key**. Only for that phone.
- For every build: add `FIRMS_MAP_KEY` in the repository's **Settings → Secrets and variables → Actions**, or in `local.properties`. It ends up inside the APK, so anyone can extract it.

Never put a key in the code.

### Signed release

Set `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` as environment variables, then run `./gradlew assembleRelease`.

## Code

| Folder | Content |
| --- | --- |
| `core/` | Places, fires, earthquakes, weather and the alert rules. No Android code, covered by tests. |
| `data/` | Downloads, settings, location, hourly alerts |
| `ui/` | Map, screens and the three languages |

## Sources

- Fires and photo from space: NASA FIRMS and NASA GIBS
- Earthquakes: EMSC, or USGS when EMSC is down
- Weather and dust: [Open-Meteo](https://open-meteo.com) (CC BY 4.0) and CAMS. **Free for non-commercial use only**: an app with ads or subscriptions needs their paid plan.
- Map: OpenFreeMap, © OpenMapTiles, data from © OpenStreetMap contributors, drawn by MapLibre
- Towns: GeoNames (CC BY 4.0). Border: Natural Earth
