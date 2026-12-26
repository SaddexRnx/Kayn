<p align="center"><a href="README.md">English</a> · <a href="README.ar.md">العربية</a> · <b>Français</b></p>

<div align="center">

<img src="docs/logo.svg" width="96" height="96" alt="Kayn">

# Kayn

<p><b>Une carte en direct de l'Algérie : feux, séismes, météo, et ce que les gens signalent autour d'eux.</b></p>

[![Télécharger](https://img.shields.io/badge/Download-Android%20APK-000000?style=for-the-badge&logo=android&logoColor=white)](https://kayn.sdxrnx.xyz)
[![Telegram](https://img.shields.io/badge/Feedback-Telegram-229ED9?style=for-the-badge&logo=telegram&logoColor=white)](https://t.me/Saddex_x)

![Beta](https://img.shields.io/badge/status-beta-ff3d1f)
![Android 7+](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)

</div>

<p align="center">
  <img src="docs/posts/intro.webp" width="32%" alt="La carte en direct">
  <img src="docs/posts/day-and-night.webp" width="32%" alt="La carte en clair et en sombre">
  <img src="docs/posts/emergency.webp" width="32%" alt="Numéros d'urgence et premiers secours">
</p>
<p align="center">
  <img src="docs/posts/report.webp" width="32%" alt="Signaler ce que vous voyez">
  <img src="docs/posts/alerts.webp" width="32%" alt="Alertes pour votre wilaya">
  <img src="docs/posts/settings.webp" width="32%" alt="Langue, thème et taille du texte">
</p>

## Pourquoi Kayn

*Kayn* (كاين) veut dire « il y a » en algérien. C'est la question que tout le monde pose, *kayn l'ma ?* (« il y a de l'eau ? »), et c'est aussi la réponse.

Quand il se passe quelque chose, l'info se perd entre les groupes Facebook, les vocaux et les rumeurs. Kayn la met sur une seule carte, avec la source et l'heure de chaque point, et dit clairement ce qu'il ne sait pas.

## Fonctions

| | |
| --- | --- |
| 🔥 **Feux** | Points chauds des 6, 12 ou 24 dernières heures vus par les satellites de la NASA. Les torchères et usines sont affichées à part. |
| 🌍 **Séismes** | Les 7 derniers jours, avec magnitude et profondeur. |
| 🌦️ **Météo** | Les 69 wilayas : chaleur, vent, pluie, orages, neige et sable. |
| 📣 **Signalements** | Coupures d'eau et d'électricité, routes fermées, accidents. Sans compte. |
| 🏠 **Ma wilaya** | Quatre jours de météo, le risque d'incendie de demain et ce qui se passe près de vous. |
| 🔔 **Alertes** | Pour votre wilaya, environ toutes les heures, même application fermée. |
| 🚑 **Urgence** | 1021, 1548, 1055, l'hôpital et la pharmacie les plus proches, un message pour rassurer la famille, et les premiers secours hors ligne. |
| ⚙️ **Réglages** | Arabe, français, anglais, thème clair ou sombre, grand texte. |

## Contre les fausses infos

Ces règles sont sur le serveur, pas dans l'application :

- **Il faut être sur place.** On ne signale ou confirme qu'à moins de **1 km**.
- **Un téléphone, une voix.** Au plus 5 signalements par heure et 15 par jour.
- **Les gens décident.** Si au moins trois personnes disent « faux » et sont plus nombreuses que celles qui confirment, le signalement est masqué.
- **Les sources se vérifient.** Un feu signalé près d'une chaleur vue par satellite l'indique.
- **Ni noms, ni accusations.** Numéros, liens et insultes sont refusés.

## Confidentialité

Pas de compte, de nom, de numéro, de publicité ni de traceur. Votre position n'est envoyée que lorsque vous faites un signalement ou y répondez, pour vérifier la règle du kilomètre. [Page de confidentialité](https://kayn.sdxrnx.xyz/privacy?lang=fr).

## Technologies

| Partie | Ce qui est utilisé |
| --- | --- |
| **Application** | Kotlin, Jetpack Compose, Material 3, WorkManager pour les alertes toutes les heures, OkHttp |
| **Carte** | MapLibre avec OpenFreeMap et OpenStreetMap, et NASA GIBS pour la photo satellite |
| **Serveur** | Cloudflare Workers et KV, en JavaScript simple, sans framework |
| **Signalements** | Supabase (PostgreSQL). Les règles sont écrites en fonctions SQL |
| **Données** | NASA FIRMS (feux), EMSC et USGS (séismes), Open-Meteo (météo, poussière) |
| **Modération** | Bot Telegram |
| **Compilation** | Gradle et GitHub Actions |

## Comment ça marche

```mermaid
flowchart LR
  NASA[NASA FIRMS] --> S
  Q[EMSC / USGS] --> S
  W[Open-Meteo] --> S
  S[Cloudflare Worker] <--> DB[(Supabase)]
  S <--> A[Kayn Android]
  S --> T[Telegram]
```

Le serveur interroge chaque source toutes les 15 minutes, une seule fois pour tout le monde. Aucun téléphone n'accède directement à la base de données.

## Ce que Kayn ne peut pas faire

Les satellites passent quelques fois par jour et leurs données arrivent environ trois heures plus tard. Ils peuvent manquer les petits feux ou ceux sous les nuages. Un point est une chaleur vue de l'espace, pas un feu confirmé.

> [!WARNING]
> Kayn n'est pas une application officielle. **Si vous voyez un feu, appelez le 1021.**

## Compiler

Il faut le JDK 17 et le SDK Android (Android Studio installe les deux).

```sh
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest
```

Pour votre propre serveur, voir la [version anglaise](README.md#run-your-own-server).

## Contribuer

1. Faites un fork et créez une branche.
2. Faites votre changement et lancez les tests.
3. Ouvrez une pull request en expliquant ce qui change et pourquoi.

Un problème, une idée ? [Telegram](https://t.me/Saddex_x) ou une issue.

## Licence

[MIT](LICENSE). Utilisez, modifiez, partagez. Les données (carte, feux, séismes, météo) gardent les conditions de leurs sources.

<div align="center"><sub>Fait en Algérie 🇩🇿 · © OpenStreetMap contributors · NASA FIRMS</sub></div>
