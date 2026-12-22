# OneForAll Downloader

**The all-in-one video downloader for Android, Windows & Linux — download videos from any site that has video.**

**دانلودر همه‌کارهٔ ویدیو برای اندروید، ویندوز و لینوکس — دانلود ویدیو از هر سایتی که ویدیو دارد**

[![Platforms](https://img.shields.io/badge/platform-Android%20%7C%20Windows%20%7C%20Linux-067EFF?style=flat-square)](#-دانلود-و-نصب)
[![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin%20Multiplatform-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/docs/multiplatform.html)
[![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-1.11-4285F4?style=flat-square)](https://www.jetbrains.com/lp/compose-multiplatform/)
[![License: MIT](https://img.shields.io/badge/license-MIT-22C55E?style=flat-square)](LICENSE)

[![GitHub stars](https://img.shields.io/github/stars/OneForAllHub/OneForAll-Downloader?style=flat-square&color=FFB300&logo=github)](https://github.com/OneForAllHub/OneForAll-Downloader/stargazers)
[![Telegram channel](https://img.shields.io/badge/Telegram-@OneForAllHub-26A5E4?style=flat-square&logo=telegram&logoColor=white)](https://t.me/OneForAllHub)
[![Telegram support](https://img.shields.io/badge/Support-@OneForAllHubBot-26A5E4?style=flat-square&logo=telegram&logoColor=white)](https://t.me/OneForAllHubBot)
[![Website](https://img.shields.io/badge/Website-OneForAllHub.github.io-067EFF?style=flat-square&logo=githubpages&logoColor=white)](https://oneforallhub.github.io/OneForAll-Downloader/)

🌐 **Landing page / صفحهٔ معرفی:** <https://oneforallhub.github.io/OneForAll-Downloader/> · **English:** <https://oneforallhub.github.io/OneForAll-Downloader/en/>

<p align="center">
  <img src="docs/screenshots/intro-fa.png" width="220" alt="OneForAll Downloader intro" />
  <img src="docs/screenshots/home-fa.png" width="220" alt="OneForAll Downloader home" />
  <img src="docs/screenshots/picker-fa.png" width="220" alt="OneForAll Downloader all qualities" />
</p>

---

## 🇬🇧 English

### What is OneForAll Downloader?
OneForAll Downloader is a free, open-source, Persian-first video downloader built with **Kotlin Multiplatform + Compose Multiplatform** for **Android, Windows and Linux**. It combines a built-in browser, an automatic media sniffer, a native HTTP/HLS downloader and the **yt-dlp** engine so you can download videos from **any site that has video**: YouTube, Instagram, Twitter/X, Dailymotion, SoundCloud, Aparat, Archive.org, plus ordinary web pages with plain `<video>` files or HLS (`.m3u8`) streams.

### Features
- **All-site support** — yt-dlp for 1800+ sites, and for everything else a WebView sniffer (Android) / HTML scanner (desktop) that detects MP4, WebM, HLS (m3u8), DASH and audio files, then falls back to the detected media sheet if extraction fails.
- **Every quality listed** — every available video and audio format is shown, with codec, FPS, bitrate and size (exact when reported, `~` estimated from bitrate × duration or probed via Range/HLS playlists).
- **Smart quality picker** — choose a single video+audio format, or a video-only stream merged automatically with the best audio via FFmpeg; convert to **MP3 / M4A** or keep the original audio stream untouched.
- **Native HTTP & HLS downloader** — pause, resume, parallel segments, AES-128 decryption, live support and progress / ETA / speed display.
- **Built-in browser** — tabs-like home, 4-column shortcuts, recent sites, bookmarks, browser history, desktop-site mode, ad-network blocking, search engine choice (Google / Bing / DuckDuckGo).
- **yt-dlp auto-update** — Android ships Python 3.12 + QuickJS + FFmpeg and self-updates yt-dlp on first run (with safe fallback to the bundled build); desktop auto-provisions yt-dlp + FFmpeg.
- **Offline library & player** — thumbnails, sorting, in-app player, share, reveal in folder (desktop) / export to Gallery (Android, automatic sync option).
- **PIN-protected vault** — move downloaded files into an app-private vault locked with a 4–8 digit PIN (PBKDF2-HMAC-SHA256).
- **Bilingual & RTL** — Persian (default, full RTL) and English; first-run language chooser + welcome screen with project support links.
- **Persistent** — settings, download queue, history, bookmarks, vault and intro/language state are saved on device.
- **Extras** — Wi-Fi-only downloads, max simultaneous downloads, default quality, optional proxy for yt-dlp, share-to-app links on Android.

### Screenshots
| Intro | Home | All qualities |
| --- | --- | --- |
| ![Intro](docs/screenshots/intro-fa.png) | ![Home](docs/screenshots/home-fa.png) | ![Qualities](docs/screenshots/picker-fa.png) |

| Progress | Finished | Settings → Help |
| --- | --- | --- |
| ![Progress](docs/screenshots/progress-fa.png) | ![Finished](docs/screenshots/finished-fa.png) | ![Settings](docs/screenshots/settings-fa.png) |

### Download & install
- **Android (APK):** [OneForAll-Downloader-1.0.0.apk](https://github.com/OneForAllHub/OneForAll-Downloader/releases/download/v1.0.0/OneForAll-Downloader-1.0.0.apk) · [all releases](https://github.com/OneForAllHub/OneForAll-Downloader/releases). Requires Android 8.0+ (arm64-v8a / x86_64).
- **Windows x64 (portable):** [OneForAll-Downloader-1.0.0-windows-x64-portable.zip](https://github.com/OneForAllHub/OneForAll-Downloader/releases/download/v1.0.0/OneForAll-Downloader-1.0.0-windows-x64-portable.zip) — unzip and run `OneForAll Downloader.exe` (bundled runtime, no Java install needed). Installer: [OneForAll-Downloader-1.0.0-windows-x64.msi](https://github.com/OneForAllHub/OneForAll-Downloader/releases/download/v1.0.0/OneForAll-Downloader-1.0.0-windows-x64.msi).
- **Linux x64 (portable):** [OneForAll-Downloader-1.0.0-linux-x64.tar.gz](https://github.com/OneForAllHub/OneForAll-Downloader/releases/download/v1.0.0/OneForAll-Downloader-1.0.0-linux-x64.tar.gz) — extract, `chmod +x "OneForAll Downloader"`, then run `./"OneForAll Downloader"` (bundled Linux JRE 17; built and packaged on Windows, not runtime-tested on Linux yet — please report issues).
- **Build from source** (JDK 17 + Android SDK for the Android app):
  ```bash
  ./gradlew :androidApp:assembleDebug        # APK → androidApp/build/outputs/apk/debug/
  ./gradlew :desktopApp:run                  # run the desktop app
  ./gradlew :shared:jvmTest                  # unit tests
  ```
  Desktop data lives in `%APPDATA%\OneForAll Downloader` (Windows) / `~/.config/oneforall-downloader` (Linux); downloads default to `Downloads/OneForAll Downloader`. On Android downloads go to `Android/data/video.ofah.downloader/files/OneForAll Downloader`.

### Tech stack
Kotlin Multiplatform · Compose Multiplatform · OkHttp · kotlinx.serialization / coroutines · [yt-dlp](https://github.com/yt-dlp/yt-dlp) · [youtubedl-android](https://github.com/yausername/youtubedl-android) 0.18.1 (Python 3.12, QuickJS, FFmpeg) · FFmpeg · Media3/ExoPlayer (Android).

### Support the project ❤️
This app is free and open source. If it helps you:
- ⭐ **Star this repository** — [github.com/OneForAllHub/OneForAll-Downloader](https://github.com/OneForAllHub/OneForAll-Downloader/stargazers)
- 📣 **Telegram channel:** <https://t.me/OneForAllHub>
- 💬 **Support / contact the developer:** <https://t.me/OneForAllHubBot>
- 🐞 **Issues & ideas:** [GitHub Issues](https://github.com/OneForAllHub/OneForAll-Downloader/issues)

---

## 🇮🇷 فارسی

### OneForAll Downloader چیست؟
**OneForAll Downloader** یک دانلودر ویدیوی رایگان و متن‌باز است که با **Kotlin Multiplatform + Compose Multiplatform** برای **اندروید، ویندوز و لینوکس** ساخته شده. مرورگر داخلی، شناسایی خودکار رسانه، دانلودر بومی HTTP/HLS و موتور **yt-dlp** را یک‌جا دارد تا از **هر سایتی که ویدیو دارد** دانلود کنید: یوتیوب، اینستاگرام، توییتر/X، دیلی‌موشن، ساندکلاد، آپارات، Archive.org و حتی صفحات معمولی وب با فایل‌های `<video>` مستقیم یا استریم‌های HLS (`.m3u8`).

### امکانات
- **پشتیبانی از هر سایت** — yt-dlp برای بیش از ۱۸۰۰ سایت؛ برای بقیه، Sniffer وب‌ویو (اندروید) یا اسکنر HTML (دسکتاپ) فایل‌های MP4، WebM، HLS (m3u8)، DASH و صوتی را پیدا می‌کند و اگر استخراج yt-dlp شکست خورد، لیست رسانه‌های شناسایی‌شده با دکمهٔ دانلود باقی می‌ماند.
- **نمایش همهٔ کیفیت‌ها** — تمام فرمت‌های ویدیو و صدا با کدک، FPS، بیتریت و حجم نمایش داده می‌شوند (حجم دقیق اگر سایت بدهد، در غیر این صورت `~` با تخمین بیتریت × مدت یا Probe واقعی از روی فایل / پلی‌لیست HLS).
- **انتخاب هوشمند کیفیت** — فرمت ترکیبی، یا ویدیوی بی‌صدا که خودکار با بهترین صدا و FFmpeg ادغام می‌شود؛ تبدیل به **MP3 / M4A** یا نگه‌داشتن صدای اصلی بدون دست‌خوردگی.
- **دانلودر بومی HTTP و HLS** — توقف/ادامه، سگمنت‌های موازی، رمزگشایی AES-128، پشتیبانی زنده، نمایش سرعت / زمان باقی‌مانده / درصد.
- **مرورگر داخلی** — صفحهٔ خانه با شورتکات‌های ۴ستونه، سایت‌های اخیر، نشان‌شده‌ها، تاریخچه، حالت سایت دسکتاپ، مسدودسازی شبکه‌های تبلیغاتی، انتخاب موتور جستجو (Google / Bing / DuckDuckGo).
- **به‌روزرسانی خودکار yt-dlp** — اندروید با Python 3.12 + QuickJS + FFmpeg همراه است و در اولین اجرا yt-dlp را به‌روز می‌کند (با بازگشت ایمن به نسخهٔ داخلی)؛ دسکتاپ yt-dlp و FFmpeg را خودکار نصب می‌کند.
- **کتابخانه و پخش آفلاین** — بندانگشتی واقعی، مرتب‌سازی، پخش، اشتراک‌گذاری، نمایش در پوشه (دسکتاپ) / خروجی به گالری (اندروید با همگام‌سازی خودکار).
- **گاوصندوق رمزدار** — انتقال فایل‌ها به گاوصندوق خصوصی با رمز ۴ تا ۸ رقمی (PBKDF2-HMAC-SHA256).
- **دو زبانه و راست‌به‌چپ** — فارسی (پیش‌فرض، RTL کامل) و English؛ در اولین اجرا انتخاب زبان + صفحهٔ معرفی با لینک‌های حمایت از پروژه نمایش داده می‌شود.
- **ذخیره‌سازی کامل** — تنظیمات، صف دانلود، تاریخچه، نشان‌شده‌ها، گاوصندوق و وضعیت زبان/معرفی روی دستگاه ذخیره می‌شوند.
- **موارد بیشتر** — دانلود فقط با وای‌فای، حداکثر دانلود همزمان، کیفیت پیش‌فرض، پروکسی اختیاری برای yt-dlp، دریافت لینک از طریق Share در اندروید.

### دانلود و نصب
- **اندروید (APK):** [OneForAll-Downloader-1.0.0.apk](https://github.com/OneForAllHub/OneForAll-Downloader/releases/download/v1.0.0/OneForAll-Downloader-1.0.0.apk) · [همهٔ نسخه‌ها](https://github.com/OneForAllHub/OneForAll-Downloader/releases). نیازمند اندروید ۸ به بالا (arm64-v8a / x86_64).
- **ویندوز x64 (پرتابل):** [OneForAll-Downloader-1.0.0-windows-x64-portable.zip](https://github.com/OneForAllHub/OneForAll-Downloader/releases/download/v1.0.0/OneForAll-Downloader-1.0.0-windows-x64-portable.zip) — از حالت فشرده خارج کنید و `OneForAll Downloader.exe` را اجرا کنید (رانتایم همراه است و به نصب جاوا نیاز ندارد). نصب‌کننده: [OneForAll-Downloader-1.0.0-windows-x64.msi](https://github.com/OneForAllHub/OneForAll-Downloader/releases/download/v1.0.0/OneForAll-Downloader-1.0.0-windows-x64.msi).
- **لینوکس x64 (پرتابل):** [OneForAll-Downloader-1.0.0-linux-x64.tar.gz](https://github.com/OneForAllHub/OneForAll-Downloader/releases/download/v1.0.0/OneForAll-Downloader-1.0.0-linux-x64.tar.gz) — استخراج کنید، `chmod +x "OneForAll Downloader"` بزنید و `./"OneForAll Downloader"` را اجرا کنید (JRE 17 لینوکس همراه است؛ بسته‌بندی روی ویندوز انجام شده و هنوز روی لینوکس اجرا/تست نشده است — لطفاً مشکلات را گزارش دهید).
- **ساخت از سورس** (JDK 17 و Android SDK برای نسخهٔ اندروید):
  ```bash
  ./gradlew :androidApp:assembleDebug        # APK → androidApp/build/outputs/apk/debug/
  ./gradlew :desktopApp:run                  # اجرای نسخهٔ دسکتاپ
  ./gradlew :shared:jvmTest                  # تست‌ها
  ```
  داده‌های دسکتاپ: `%APPDATA%\OneForAll Downloader` در ویندوز و `~/.config/oneforall-downloader` در لینوکس؛ دانلودها به‌طور پیش‌فرض در `Downloads/OneForAll Downloader`. در اندروید دانلودها در `Android/data/video.ofah.downloader/files/OneForAll Downloader` ذخیره می‌شوند.

### حمایت از پروژه ❤️
این برنامه رایگان و متن‌باز است. اگر برایتان مفید بود:
- ⭐ **ستاره دادن در گیت‌هاب** — [github.com/OneForAllHub/OneForAll-Downloader](https://github.com/OneForAllHub/OneForAll-Downloader/stargazers)
- 📣 **کانال تلگرام:** <https://t.me/OneForAllHub>
- 💬 **ارتباط با سازنده / پشتیبانی:** <https://t.me/OneForAllHubBot>
- 🐞 **گزارش مشکل و پیشنهاد:** [GitHub Issues](https://github.com/OneForAllHub/OneForAll-Downloader/issues)

---

### Disclaimer / سلب مسئولیت
OneForAll Downloader is a generic media download tool and does not host, index or distribute any content. It does not bypass DRM. Respect copyright and the terms of use of the websites you visit; only download content you are allowed to save. / این برنامه یک ابزار عمومی دانلود رسانه است، محتوایی میزبانی یا توزیع نمی‌کند، DRM را دور نمی‌زند و مسئولیت رعایت قوانین کپی‌رایت و شرایط استفادهٔ سایت‌ها با کاربر است.

### Credits
[yt-dlp](https://github.com/yt-dlp/yt-dlp) · [youtubedl-android](https://github.com/yausername/youtubedl-android) · [FFmpeg](https://ffmpeg.org/) · [OkHttp](https://square.github.io/okhttp/) · Kotlin & Compose Multiplatform by JetBrains.

MIT License © [OneForAllHub](https://github.com/OneForAllHub)
