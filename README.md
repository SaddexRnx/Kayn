# Kayen كاين

"Kayen" is Algerian for "there is". It is the question people ask, *kayen l'ma?*, and the answer.

An Android app that shows what is happening in Algeria: possible fires, earthquakes, weather, and what people report, like water cuts and closed roads. Arabic, French and English.

Everything on the map comes from a real source with its real time, or from people, and then it says how many confirmed it. If no satellite has passed, the app says so. It never says "all clear".

## What it does

- **Fires** of the last 6, 12 or 24 hours, seen by NASA satellites. Red is under 6 hours old, orange under 12, yellow under 24.
- **Flares and factories** that glow almost every day are small grey dots, not fires.
- **Earthquakes** of the last 7 days, with magnitude, depth and what it usually feels like.
- **Weather** for the 69 wilayas, with signs for heat, wind, heavy rain, storms, snow, sand and fire weather.
- **Public reports**: water and power cuts, closed roads, accidents and more, without an account. Others tap "Me too", "It's over" or "This is wrong". Old ones disappear by themselves.
- **My wilaya**: four days of weather, tomorrow's fire risk, and what happens around you.
- **Alerts** for your wilaya, about every hour, also when the app is closed.
- **Emergency**: Civil Protection 1021, Police 1548, Gendarmerie 1055, the nearest hospital, pharmacy and fire station, an "I'm safe" message, and guides that work offline (heater gas, earthquake, flood, forest fire).
- **Maps**: light, dark, or NASA's photo of yesterday from space. **Search** in 69 wilayas and about 1,500 communes.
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

### Server

The app talks to one small server, in [`server/`](server), on Cloudflare's free plan. It asks NASA, the earthquake and the weather services every 15 minutes for everybody, so the number of users doesn't use up their limits. The NASA key is a secret on that server (`FIRMS_MAP_KEY`) and is never in the app or in this repository.

Reports are in a Supabase database. [`server/reports.sql`](server/reports.sql) creates it, with the rules: 5 reports an hour per phone, no phone numbers or links, places rounded to about 100 m. Phones never reach the database, only the server does. To hide a bad report, run this in Supabase's SQL editor:

```
update radar.reports set hidden = true where id = '...';
```

To run your own copy, set your addresses in `server/wrangler.jsonc`, `server/worker.js` and `SERVER` in `app/build.gradle.kts`.

### Signed release

Set `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` as environment variables, then run `./gradlew assembleRelease`.

## Code

| Folder | Content |
| --- | --- |
| `core/` | Places, fires, earthquakes, weather and the alert rules. No Android code, covered by tests. |
| `data/` | Downloads, settings, location, hourly alerts |
| `ui/` | Map, screens and the three languages |
| `server/` | The server and the database of the reports |

## Sources

- Fires and photo from space: NASA FIRMS and NASA GIBS
- Earthquakes: EMSC, or USGS when EMSC is down
- Weather and dust: [Open-Meteo](https://open-meteo.com) (CC BY 4.0) and CAMS. **Free for non-commercial use only**: an app with ads or subscriptions needs their paid plan.
- Map: OpenFreeMap, © OpenMapTiles, data from © OpenStreetMap contributors, drawn by MapLibre
- Towns: GeoNames (CC BY 4.0). Border: Natural Earth
