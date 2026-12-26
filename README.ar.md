<p align="center"><a href="README.md">English</a> · <b>العربية</b> · <a href="README.fr.md">Français</a></p>

<div align="center">

<img src="docs/logo.svg" width="96" height="96" alt="Kayn">

# Kayn

<p dir="rtl"><b>خريطة حيّة للجزائر: الحرائق والزلازل والطقس، وما يبلّغ عنه الناس من حولك.</b></p>

[![تحميل](https://img.shields.io/badge/Download-Android%20APK-000000?style=for-the-badge&logo=android&logoColor=white)](https://kayn.sdxrnx.xyz)
[![تيليغرام](https://img.shields.io/badge/Feedback-Telegram-229ED9?style=for-the-badge&logo=telegram&logoColor=white)](https://t.me/Saddex_x)

![Beta](https://img.shields.io/badge/status-beta-ff3d1f)
![Android 7+](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)

</div>

<p align="center">
  <img src="docs/posts/intro.webp" width="32%" alt="اعرف ما يحدث حولك">
  <img src="docs/posts/day-and-night.webp" width="32%" alt="نهارًا وليلًا">
  <img src="docs/posts/emergency.webp" width="32%" alt="أرقام الطوارئ والإسعافات الأولية">
</p>
<p align="center">
  <img src="docs/posts/report.webp" width="32%" alt="أبلغ عمّا تراه">
  <img src="docs/posts/alerts.webp" width="32%" alt="تنبيهات لولايتك">
  <img src="docs/posts/settings.webp" width="32%" alt="اللغة والمظهر وحجم الخط">
</p>

<div dir="rtl">

## لماذا Kayn؟

«كاين» هو السؤال الذي نطرحه كل يوم: كاين الما؟ كاين الضو؟ وهو الجواب أيضًا.

عندما يحدث شيء، يتفرق الخبر بين مجموعات فيسبوك والرسائل الصوتية والإشاعات. يجمعه Kayn في خريطة واحدة، مع مصدر كل نقطة ووقتها، ويقول بوضوح ما لا يعرفه.

## ماذا يوجد فيه؟

| | |
| --- | --- |
| 🔥 **الحرائق** | نقاط الحرارة التي رصدتها أقمار ناسا في آخر 6 أو 12 أو 24 ساعة. شعلات الغاز والمصانع تظهر وحدها حتى لا تُحسب حرائق. |
| 🌍 **الزلازل** | آخر 7 أيام، مع القوة والعمق. |
| 🌦️ **الطقس** | الولايات الـ69: الحر والرياح والمطر والعواصف والثلج والرمال. |
| 📣 **بلاغات الناس** | انقطاع الماء والكهرباء والطرق المغلقة والحوادث، دون حساب. |
| 🏠 **ولايتي** | طقس أربعة أيام، وخطر الحرائق غدًا، وما يحدث قربك. |
| 🔔 **التنبيهات** | لولايتك، كل ساعة تقريبًا، حتى والتطبيق مغلق. |
| 🚑 **الطوارئ** | 1021 و1548 و1055، وأقرب مستشفى وصيدلية، ورسالة تطمئن بها عائلتك، وإسعافات أولية تعمل دون إنترنت. |
| ⚙️ **الإعدادات** | العربية والفرنسية والإنجليزية، وضع فاتح أو داكن، وخط كبير. |

## ضد الأخبار الكاذبة

هذه القواعد في الخادم وليست في التطبيق، فلا يمكن إيقافها من الهاتف:

- **يجب أن تكون هناك.** لا تبلّغ أو تؤكد إلا على بعد أقل من **1 كم** منك.
- **هاتف واحد، صوت واحد.** خمسة بلاغات في الساعة و15 في اليوم على الأكثر.
- **الناس تقرر.** إذا قال ثلاثة أشخاص على الأقل «خطأ» وكانوا أكثر ممن أكدوا، يختفي البلاغ.
- **المصادر تراقب بعضها.** بلاغ الحريق القريب من حرارة رصدها القمر الصناعي يذكر ذلك.
- **لا أسماء ولا اتهامات.** تُرفض أرقام الهواتف والروابط والشتائم.

## الخصوصية

لا حساب ولا اسم ولا رقم هاتف ولا إعلانات ولا تتبّع. لا يُرسل موقعك إلا عندما تبلّغ أو تجيب على بلاغ، للتحقق من قاعدة 1 كم. [صفحة الخصوصية](https://kayn.sdxrnx.xyz/privacy?lang=ar).

## التقنيات

| الجزء | ما يستعمله |
| --- | --- |
| **التطبيق** | Kotlin وJetpack Compose وMaterial 3، وWorkManager للتنبيهات كل ساعة، وOkHttp |
| **الخريطة** | MapLibre مع OpenFreeMap وOpenStreetMap، وصور الأقمار الصناعية من NASA GIBS |
| **الخادم** | Cloudflare Workers وKV، بلغة JavaScript ومن دون أي إطار عمل |
| **البلاغات** | Supabase (PostgreSQL)، والقواعد مكتوبة في دوال SQL |
| **البيانات** | NASA FIRMS للحرائق، وEMSC وUSGS للزلازل، وOpen-Meteo للطقس والغبار |
| **المراقبة** | بوت تيليغرام |
| **البناء** | Gradle وGitHub Actions |

## كيف يعمل؟

```mermaid
flowchart LR
  NASA[NASA FIRMS] --> S
  Q[EMSC / USGS] --> S
  W[Open-Meteo] --> S
  S[Cloudflare Worker] <--> DB[(Supabase)]
  S <--> A[Kayn Android]
  S --> T[Telegram]
```

يسأل الخادم كل المصادر كل 15 دقيقة مرة واحدة للجميع. لا يصل أي هاتف إلى قاعدة البيانات مباشرة.

## ما لا يستطيع فعله

تمر الأقمار الصناعية بضع مرات في اليوم، وتصل بياناتها بعد نحو ثلاث ساعات. قد لا ترى الحرائق الصغيرة أو التي تحت السحب. النقطة هي حرارة شوهدت من الفضاء، وليست حريقًا مؤكدًا.

> [!WARNING]
> Kayn تطبيق غير رسمي ولا يعوّض الحماية المدنية. **إذا رأيت حريقًا فاتصل بالرقم 1021.**

## البناء

تحتاج إلى JDK 17 وAndroid SDK (يثبّتهما Android Studio).

</div>

```sh
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest
```

<div dir="rtl">

لتشغيل خادمك الخاص، راجع [النسخة الإنجليزية](README.md#run-your-own-server).

## شارك في التطوير

1. اعمل Fork للمشروع وأنشئ فرعًا.
2. عدّل ثم شغّل الاختبارات.
3. افتح Pull request واشرح ماذا غيّرت ولماذا.

يمكنك البدء بتحسين الصياغة العربية، أو إضافة مستشفيات وصيدليات ناقصة، أو التجربة على هواتف قديمة. مشكلة أو فكرة؟ [تيليغرام](https://t.me/Saddex_x) أو افتح Issue.

</div>

<div dir="rtl">

## الرخصة

[MIT](LICENSE). استعمله وعدّله وشاركه. أما بيانات الخريطة والحرائق والزلازل والطقس فتبقى بشروط مصادرها.

</div>

<div align="center"><sub>صُنع في الجزائر 🇩🇿 · © OpenStreetMap contributors · NASA FIRMS</sub></div>
