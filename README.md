<p align="center"><b>English</b> · <a href="README.ar.md">العربية</a> · <a href="README.fr.md">Français</a></p>

<div align="center">

<img src="docs/logo.svg" width="96" height="96" alt="Kayn logo">

# Kayn

**A live map of Algeria: fires, earthquakes, weather, and what people report around them.**

<p dir="rtl"><b>كاين؟</b> خريطة حيّة للجزائر: الحرائق، الزلازل، الطقس، وما يبلّغ عنه الناس من حولك.</p>

[![Download](https://img.shields.io/badge/Download-Android%20APK-000000?style=for-the-badge&logo=android&logoColor=white)](https://kayn.sdxrnx.xyz)
[![Telegram](https://img.shields.io/badge/Feedback-Telegram-229ED9?style=for-the-badge&logo=telegram&logoColor=white)](https://t.me/Saddex_x)

![Beta](https://img.shields.io/badge/status-beta-ff3d1f)
![Android 7+](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![Languages](https://img.shields.io/badge/languages-العربية%20·%20Français%20·%20English-555)
![No account](https://img.shields.io/badge/account-not%20needed-555)

</div>

<p align="center">
  <img src="docs/posts/intro.webp" width="32%" alt="Know what is happening around you: the live map">
  <img src="docs/posts/day-and-night.webp" width="32%" alt="The map in light and dark">
  <img src="docs/posts/emergency.webp" width="32%" alt="Emergency numbers and first aid">
</p>
<p align="center">
  <img src="docs/posts/report.webp" width="32%" alt="Report what you see">
  <img src="docs/posts/alerts.webp" width="32%" alt="Alerts for your wilaya">
  <img src="docs/posts/settings.webp" width="32%" alt="Language, theme and text size">
</p>

---

## Why Kayn

*Kayn* (كاين) is Algerian for "there is". It is the question people ask, *kayn l'ma?* ("is there water?"), and the answer.

When something happens, the news is spread over Facebook groups, voice notes and rumours. Kayn puts it on one map, with the source and the time of every point, and it says plainly what it does not know. If no satellite has passed, the app says so. It never says "all clear".

## Features

| | |
| --- | --- |
| 🔥 **Fires** | Hot spots of the last 6, 12 or 24 hours from NASA satellites. Flares and factories that glow every day are shown apart, so they aren't taken for fires. |
| 🌍 **Earthquakes** | The last 7 days, with magnitude, depth and what it usually feels like. |
| 🌦️ **Weather** | All 69 wilayas, with signs for heat, wind, heavy rain, storms, snow, sand and fire weather. |
| 📣 **Public reports** | Water and power cuts, closed roads, accidents and more. No account needed. Others confirm, close or reject them. |
| 🏠 **My wilaya** | Four days of weather, tomorrow's fire risk and what is happening around you. |
| 🔔 **Alerts** | For your wilaya, about every hour, even when the app is closed. |
| 🚑 **Emergency** | Civil Protection 1021, Police 1548, Gendarmerie 1055, the nearest hospital, pharmacy and fire station, an "I'm safe" message, and first-aid guides that work offline. |
| 🗺️ **Maps** | Light, dark, or yesterday's photo from space. Search in 69 wilayas and about 1,500 communes. |
| 📴 **Offline** | The last data and the map you have already seen stay available. |
| ⚙️ **Settings** | Language, light or dark, larger text, alerts, permissions, and "delete my data". |

## Built against fake news

A map that anyone can write on is only useful if people can trust it. Every report goes through these rules on the server, not in the app, so they can't be switched off:

- **You must be there.** You can only report or confirm something within **1 km** of where you are.
- **One phone, one voice.** Each phone counts once per report. At most 5 reports an hour and 15 a day.
- **People decide.** When at least three people say "This is wrong", and they outnumber those who confirm, the report is hidden. A report confirmed by others stays longer.
- **Trust is earned.** Phones whose reports keep being rejected are held for review. Phones that spam are blocked.
- **Sources check each other.** A fire report next to satellite heat says so. A flood report with no rain forecast says so too.
- **No names, no blame.** Phone numbers, links and insults are refused. Places are rounded to about 100 m.
- **A human looks.** Flagged reports go to the moderator on Telegram, with Hide, Keep and Block buttons.

## Privacy

No account, no name, no phone number, no ads, no trackers. Your position is used on the phone, and it is sent only when you make or answer a report, to check the 1 km rule. Reports disappear by themselves after a few hours. Read the full [privacy page](https://kayn.sdxrnx.xyz/privacy).

## Technology

| Part | What it uses |
| --- | --- |
| **App** | Kotlin, Jetpack Compose, Material 3, WorkManager for the hourly alerts, OkHttp |
| **Map** | MapLibre with OpenFreeMap and OpenStreetMap, plus NASA GIBS for the photo from space |
| **Server** | Cloudflare Workers and KV, plain JavaScript, no framework |
| **Reports** | Supabase (PostgreSQL). The rules are written in SQL functions |
| **Data** | NASA FIRMS (fires), EMSC and USGS (earthquakes), Open-Meteo (weather, dust) |
| **Moderation** | Telegram bot |
| **Build** | Gradle and GitHub Actions |

## How it works

```mermaid
flowchart LR
  NASA[NASA FIRMS] --> S
  Q[EMSC and USGS<br/>earthquakes] --> S
  W[Open-Meteo<br/>weather] --> S
  S[Kayn server<br/>Cloudflare Worker] <--> DB[(Reports<br/>Supabase)]
  S <--> A[Kayn app<br/>Android]
  S --> T[Moderator<br/>Telegram]
```

The server asks every source every 15 minutes for everybody, so the number of users never uses up their limits. Phones never reach the database directly, only the server does. The NASA key is a secret on the server, never in the app or in this repository.

## What it can't do

Satellites pass a few times a day, and NASA publishes the data about three hours later. They can miss small fires and fires under cloud or smoke. A point is heat seen from space, not a confirmed fire. Weather signs are a forecast, not official warnings.

> [!WARNING]
> Don't rely on this app for your safety. **If you see a fire, call 1021.**

## Build

You need JDK 17 and the Android SDK (Android Studio installs both).

```sh
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # tests
```

GitHub builds every push. The APK is under **Actions → the run → Artifacts**. Publishing a release with a `v*` tag sends the APK to the download page by itself.

### Run your own server

| File | What it is |
| --- | --- |
| [`server/worker.js`](server/worker.js) | The Cloudflare Worker: data, reports, the download page and Telegram |
| [`server/reports.sql`](server/reports.sql) | The reports database and its rules |
| [`server/trust.sql`](server/trust.sql) | The anti-fake rules: 1 km, trust per phone, moderation |
| [`server/wrangler.jsonc`](server/wrangler.jsonc) | Worker settings |

Secrets on the worker: `FIRMS_MAP_KEY` (NASA) and, for moderation, `TELEGRAM_TOKEN`. Set your own addresses in `server/wrangler.jsonc`, `server/worker.js` and `SERVER` in `app/build.gradle.kts`.

## Code

| Folder | Content |
| --- | --- |
| `app/…/core/` | Places, fires, earthquakes, weather and the alert rules. No Android code, covered by tests. |
| `app/…/data/` | Downloads, reports, settings, location, hourly alerts |
| `app/…/ui/` | Map, screens and the three languages |
| `server/` | The server and the database |

## Contributing

You can fix something, translate it better, or build a new feature:

1. Fork the repository and make a branch.
2. Make your change, then run `./gradlew testDebugUnitTest`.
3. Open a pull request and say what it changes and why.

Good places to start: better Arabic or French wording, missing hospitals and pharmacies, and tests on older phones.

## Feedback

Kayn is in beta. Found a problem or have an idea? Write on [Telegram](https://t.me/Saddex_x) or open an issue.

## License

[MIT](LICENSE). Use it, change it, share it. The map, fire, earthquake and weather data keep the terms of their own sources.

<div align="center"><sub>Made in Algeria 🇩🇿 · Map data © OpenStreetMap contributors · Fire data: NASA FIRMS</sub></div>
