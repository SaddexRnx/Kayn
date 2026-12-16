# Radar DZ

An Android app that shows possible fires in Algeria, seen by NASA satellites. Arabic, French and English.

Every point on the map is a real satellite measurement with its real time. If no satellite has passed, the app says so. It never says "all clear".

## What it does

- **Map**: possible fires of the last 6, 12 or 24 hours. Red is under 6 hours old, orange under 12, yellow under 24.
- **Usual heat sources**: gas flares, cement works and steelworks glow almost every day. They are small grey dots and don't count as fires.
- **Places**: each fire is named by its nearest town, with all 69 wilayas and about 1,500 communes to search.
- **Near me**: possible fires within 50 km. Your position stays on the phone.
- **Emergency**: opens the dialer with Civil Protection (1021), Police (1548) or Gendarmerie (1055).
- **Offline**: the last data and the map you have already seen stay available.

## What it can't do

Satellites pass a few times a day, and NASA publishes the data about three hours later. They can miss small fires and fires under cloud or smoke. A point is heat seen from space, not a confirmed fire. **Don't rely on this app for safety. If you see a fire, call 1021.**

## Build

You need JDK 17 and the Android SDK (Android Studio installs both).

```
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # tests
```

GitHub builds every pull request too. The APK is under **Actions → the run → Artifacts**.

### Optional keys

The app works without any key. Put keys in `local.properties` on your computer, or in the repository's **Settings → Secrets → Actions**. Never put them in the code. They end up inside the APK, so use free keys only.

| Name | What it changes |
| --- | --- |
| `FIRMS_MAP_KEY` | An update takes a few KB instead of about 10 MB. Free from [NASA FIRMS](https://firms.modaps.eosdis.nasa.gov/api/map_key/). |
| `CARTO_KEY` | Uses CARTO's dark map instead of OpenStreetMap's own tiles. |

OpenStreetMap's tile server is run by volunteers for light use. Get a map provider before publishing the app widely.

### Signed release

Set `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` as environment variables, then run `./gradlew assembleRelease`.

## Code

| Folder | Content |
| --- | --- |
| `core/` | Map maths, places, reading and grouping detections. No Android code, covered by tests. |
| `data/` | NASA download, map tiles, location |
| `ui/` | Screens and the three languages |

## Sources

- Fires: NASA FIRMS (VIIRS on NOAA-20, NOAA-21 and Suomi NPP)
- Map: © OpenStreetMap contributors
- Towns: GeoNames (CC BY 4.0)
- Border: Natural Earth
