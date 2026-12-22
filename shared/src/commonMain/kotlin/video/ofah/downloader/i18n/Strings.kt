package video.ofah.downloader.i18n

import video.ofah.downloader.model.AppLanguage
import video.ofah.downloader.model.CandidateKind
import video.ofah.downloader.model.FormatOption
import video.ofah.downloader.model.MediaType
import video.ofah.downloader.model.TaskStatus

/** All user facing text in Persian (fa) and English (en). */
class Strings(val lang: AppLanguage) {
    private fun t(fa: String, en: String): String = if (lang == AppLanguage.FA) fa else en

    val isFa: Boolean get() = lang == AppLanguage.FA

    // ------------------------------------------------------------------ brand
    val appName get() = "OneForAll Downloader"
    val appTagline get() = t("یکی برای همه؛ دانلود ویدیو از هر سایتی", "One for all — download videos from any site")
    val versionLabel get() = "1.0.0"

    // ------------------------------------------------------------------ navigation
    val navBrowser get() = t("مرورگر", "Browser")
    val navDownloads get() = t("دانلودها", "Downloads")
    val navLibrary get() = t("کتابخانه", "Library")
    val navSettings get() = t("تنظیمات", "Settings")

    // ------------------------------------------------------------------ common
    val ok get() = t("تأیید", "OK")
    val cancel get() = t("انصراف", "Cancel")
    val close get() = t("بستن", "Close")
    val save get() = t("ذخیره", "Save")
    val delete get() = t("حذف", "Delete")
    val download get() = t("دانلود", "Download")
    val play get() = t("پخش", "Play")
    val retry get() = t("تلاش دوباره", "Retry")
    val remove get() = t("حذف از لیست", "Remove")
    val pause get() = t("توقف", "Pause")
    val resume get() = t("ادامه", "Resume")
    val startDownload get() = t("شروع دانلود", "Start download")
    val copyLink get() = t("کپی لینک", "Copy link")
    val linkCopied get() = t("لینک کپی شد", "Link copied")
    val preview get() = t("پیش‌نمایش", "Preview")
    val clear get() = t("پاک کردن", "Clear")
    val lock get() = t("قفل کردن", "Lock")
    val unlock get() = t("باز کردن", "Unlock")
    val change get() = t("تغییر", "Change")
    val update get() = t("به‌روزرسانی", "Update")
    val loading get() = t("در حال بارگذاری…", "Loading…")
    val recommended get() = t("پیشنهادی", "Recommended")
    val file get() = t("فایل", "File")
    val unknown get() = t("نامشخص", "Unknown")
    val bestQuality get() = t("بهترین کیفیت", "Best quality")

    // ------------------------------------------------------------------ browser
    val urlHint get() = t("آدرس صفحه یا لینک ویدیو را وارد کنید…", "Enter a page address or video link…")
    val go get() = t("برو", "Go")
    val back get() = t("بازگشت", "Back")
    val forward get() = t("جلو", "Forward")
    val refresh get() = t("بارگذاری مجدد", "Reload")
    val stop get() = t("توقف", "Stop")
    val scanPage get() = t("اسکن صفحه", "Scan page")
    val scanningPage get() = t("در حال اسکن صفحه…", "Scanning page…")
    val extractWithYtDlp get() = t("استخراج با yt-dlp", "Extract with yt-dlp")
    val extracting get() = t("در حال استخراج کیفیت‌ها…", "Extracting formats…")
    val extractFailed get() = t("استخراج ناموفق بود", "Extraction failed")
    val openInSystemBrowser get() = t("باز کردن در مرورگر سیستم", "Open in system browser")
    val addBookmark get() = t("افزودن به نشان‌شده‌ها", "Add bookmark")
    val removeBookmark get() = t("حذف از نشان‌شده‌ها", "Remove bookmark")
    val bookmarkAdded get() = t("به نشان‌شده‌ها اضافه شد", "Bookmark added")
    val bookmarkRemoved get() = t("از نشان‌شده‌ها حذف شد", "Bookmark removed")
    val bookmarks get() = t("نشان‌شده‌ها", "Bookmarks")
    val noBookmarks get() = t("هنوز سایتی را نشان نکرده‌اید", "No bookmarked sites yet")
    val quickLinks get() = t("دسترسی سریع", "Quick access")
    val startHintBrowser get() = t("یک سایت را باز کنید؛ ویدیوها به‌صورت خودکار شناسایی می‌شوند. یا لینک را مستقیم در کادر بالا وارد کنید.", "Open a site and videos are detected automatically, or paste a direct link above.")
    val startHintDesktop get() = t("آدرس صفحه یا لینک ویدیو را وارد کنید و «برو» را بزنید؛ صفحه اسکن می‌شود و کیفیت‌ها با yt-dlp استخراج می‌شوند.", "Enter a page or video link and press Go. The page is scanned and formats are extracted with yt-dlp.")
    val startHintShare get() = t("در برنامه‌های دیگر روی «اشتراک‌گذاری» بزنید و OneForAll Downloader را انتخاب کنید تا لینک مستقیم دانلود شود.", "Share a link from any app and pick OneForAll Downloader to download it right away.")
    val detectedMedia get() = t("رسانه‌های شناسایی‌شده", "Detected media")
    val noMediaFound get() = t("هنوز رسانه‌ای شناسایی نشده", "No media detected yet")
    val noMediaHint get() = t("صفحه را باز کنید یا ویدیو را پخش کنید تا لینک‌ها اینجا ظاهر شوند. برای سایت‌های پیچیده از «استخراج با yt-dlp» استفاده کنید.", "Browse or play the video so links show up here. For complex sites use “Extract with yt-dlp”.")
    val foundMedia get() = t("رسانه پیدا شد", "media found")
    val formatsReady get() = t("کیفیت آماده دانلود", "formats ready")
    fun mediaFound(n: Int) = t("$n رسانه پیدا شد", "$n media found")
    fun formatsFound(n: Int) = t("$n کیفیت آماده دانلود", "$n formats ready")
    fun variantsCount(n: Int) = t("$n کیفیت", "$n qualities")
    val noMediaShort get() = t("ویدیویی پیدا نشد؛ برای اسکن دوباره بزنید", "Nothing detected yet — tap to scan again")
    val showResults get() = t("نمایش نتایج", "Show results")
    val pageInfo get() = t("مشخصات صفحه", "Page info")
    val noPageTitle get() = t("بدون عنوان", "Untitled")
    val errorLabel get() = t("خطا", "Error")

    // ------------------------------------------------------------------ kinds / sources
    fun kindLabel(kind: CandidateKind): String = when (kind) {
        CandidateKind.VIDEO -> t("ویدیو", "Video")
        CandidateKind.AUDIO -> t("صدا", "Audio")
        CandidateKind.HLS -> "HLS (m3u8)"
        CandidateKind.DASH -> "DASH (mpd)"
        CandidateKind.IMAGE -> t("تصویر", "Image")
        CandidateKind.DOCUMENT -> t("سند / فایل", "Document")
        CandidateKind.PAGE -> t("صفحه", "Page")
        CandidateKind.OTHER -> t("رسانه", "Media")
    }

    fun mediaTypeLabel(type: MediaType): String = when (type) {
        MediaType.VIDEO -> t("ویدیو", "Video")
        MediaType.AUDIO -> t("صدا", "Audio")
        MediaType.IMAGE -> t("تصویر", "Image")
        MediaType.DOCUMENT -> t("فایل", "Document")
        MediaType.OTHER -> t("رسانه", "Media")
    }

    // ------------------------------------------------------------------ formats
    fun videoQualityTitle(option: FormatOption): String {
        val h = option.height
        return when {
            h != null -> "${h}p"
            !option.note.isNullOrBlank() -> option.note!!
            else -> t("ویدیو", "Video")
        }
    }

    fun audioQualityTitle(option: FormatOption): String {
        return when {
            option.id == "audio-original" -> t("صدای اصلی", "Original audio")
            option.needsConversion && option.audioFormat == "mp3" -> "MP3"
            option.needsConversion && option.audioFormat == "m4a" -> "M4A"
            option.ext == "webm" || option.acodec?.lowercase()?.startsWith("opus") == true -> "OPUS"
            option.ext == "m4a" -> "M4A"
            option.ext == "mp3" -> "MP3"
            else -> option.ext.uppercase()
        }
    }

    val videoSection get() = t("کیفیت ویدیو", "Video quality")
    val audioSection get() = t("فقط صدا", "Audio only")
    val convertNote get() = t("تبدیل با ffmpeg", "Converted with ffmpeg")
    val playlistTitle get() = t("لیست پخش", "Playlist")
    fun playlistCount(n: Int) = t("$n ویدیو در این لیست", "$n videos in this playlist")
    val playlistPickHint get() = t("یکی از ویدیوها را برای دانلود انتخاب کنید:", "Pick a video to download:")
    val uploaderLabel get() = t("کانال", "Channel")
    val durationLabel get() = t("مدت", "Duration")
    val siteLabel get() = t("سایت", "Site")
    val closePlaylist get() = t("بازگشت به صفحه", "Back to page")

    // ------------------------------------------------------------------ download dialog
    val downloadOptions get() = t("تنظیمات دانلود", "Download options")
    val fileNameLabel get() = t("نام فایل", "File name")
    val saveToLabel get() = t("محل ذخیره", "Save to")
    val folderDownloads get() = t("پوشه دانلودها", "Downloads folder")
    val folderVault get() = t("گاوصندوق", "Vault")
    val vaultNeedsPin get() = t("برای ذخیره در گاوصندوق ابتدا رمز بسازید", "Set a vault PIN first to save there")
    val hlsQualityLabel get() = t("کیفیت استریم", "Stream quality")
    val chooseFormat get() = t("یک کیفیت را انتخاب کنید", "Choose a format")
    val started get() = t("به صف دانلود اضافه شد", "Added to download queue")
    fun startedNamed(name: String) = t("«$name» به صف دانلود اضافه شد", "“$name” added to the download queue")

    // ------------------------------------------------------------------ downloads
    val downloadsTitle get() = t("صف دانلود", "Download queue")
    val activeSection get() = t("در حال دانلود و در صف", "Active & queued")
    val failedSection get() = t("ناموفق", "Failed")
    val noActiveDownloads get() = t("دانلودی در جریان نیست", "No active downloads")
    val noActiveHint get() = t("از مرورگر یک ویدیو پیدا کنید و دانلود را شروع کنید.", "Find a video in the browser and start a download.")
    val goToBrowser get() = t("رفتن به مرورگر", "Open browser")
    fun librarySummary(n: Int) = t("$n فایل در کتابخانه", "$n files in library")
    val openLibrary get() = t("باز کردن کتابخانه", "Open library")
    val queuedStatus get() = t("در صف", "Queued")
    val runningStatus get() = t("در حال دانلود", "Downloading")
    val pausedStatus get() = t("متوقف شده", "Paused")
    val completedStatus get() = t("تکمیل شده", "Completed")
    val failedStatus get() = t("ناموفق", "Failed")
    fun ofTotal(done: String, total: String) = t("$done از $total", "$done of $total")
    fun segmentsStage(done: Int, total: Int) = t("قطعه $done از $total", "segment $done of $total")
    val mergingStage get() = t("ادغام قطعات…", "Merging segments…")
    val extractingAudioStage get() = t("استخراج صدا…", "Extracting audio…")
    val postProcessStage get() = t("پردازش نهایی…", "Post-processing…")
    val cancelDownload get() = t("لغو دانلود", "Cancel download")
    val downloadCompletedToast get() = t("دانلود کامل شد", "Download completed")
    val downloadFailedToast get() = t("دانلود ناموفق بود", "Download failed")

    // ------------------------------------------------------------------ library
    val libraryTitle get() = t("کتابخانه", "Library")
    val filterAll get() = t("همه", "All")
    val filterVideos get() = t("ویدیوها", "Videos")
    val filterAudio get() = t("صداها", "Audio")
    val filterImages get() = t("تصاویر", "Images")
    val filterDocs get() = t("اسناد", "Documents")
    val filterVault get() = t("گاوصندوق", "Vault")
    val emptyLibrary get() = t("کتابخانه خالی است", "Your library is empty")
    val emptyLibraryHint get() = t("فایل‌های دانلودشده اینجا نمایش داده می‌شوند و آفلاین قابل پخش هستند.", "Downloaded files appear here and can be played offline.")
    val vaultLockedTitle get() = t("گاوصندوق قفل است", "Vault is locked")
    val vaultLockedHint get() = t("برای دیدن فایل‌های خصوصی رمز را وارد کنید.", "Enter your PIN to view private files.")
    val vaultNotConfiguredTitle get() = t("گاوصندوق هنوز راه‌اندازی نشده", "Vault is not set up yet")
    val vaultNotConfiguredHint get() = t("با یک رمز، پوشه‌ای خصوصی و محافظت‌شده برای فایل‌های حساس بسازید.", "Create a PIN-protected private folder for sensitive files.")
    val setupVaultPin get() = t("ساختن رمز گاوصندوق", "Set up vault PIN")
    val vaultEmpty get() = t("گاوصندوق خالی است", "Vault is empty")
    val vaultEmptyHint get() = t("از کتابخانه، فایل‌ها را با گزینهٔ «انتقال به گاوصندوق» اینجا پنهان کنید.", "Move files here from the library using “Move to vault”.")
    val moveToVault get() = t("انتقال به گاوصندوق", "Move to vault")
    val removeFromVault get() = t("بازگردانی از گاوصندوق", "Restore from vault")
    val movedToVault get() = t("به گاوصندوق منتقل شد", "Moved to vault")
    val restoredFromVault get() = t("از گاوصندوق بازگردانده شد", "Restored from vault")
    val moveFailed get() = t("جابه‌جایی فایل ناموفق بود", "Could not move the file")
    val exportToGallery get() = t("خروجی به گالری / دانلودها", "Export to Gallery / Downloads")
    val exporting get() = t("در حال خروجی گرفتن…", "Exporting…")
    fun exportedTo(path: String) = t("در «$path» ذخیره شد", "Saved to “$path”")
    val exportFailed get() = t("خروجی گرفتن ناموفق بود", "Export failed")
    val revealInFolder get() = t("نمایش در پوشه", "Show in folder")
    val shareFile get() = t("اشتراک‌گذاری", "Share")
    val deleteFileTitle get() = t("حذف فایل", "Delete file")
    fun deleteFileMessage(name: String) = t("فایل «$name» برای همیشه حذف شود؟", "Permanently delete “$name”?")
    val fileMissing get() = t("فایل در حافظه پیدا نشد", "File not found on storage")
    val savedIn get() = t("ذخیره در", "Saved in")

    // ------------------------------------------------------------------ PIN
    val pinTitleSetup get() = t("ساختن رمز گاوصندوق", "Create vault PIN")
    val pinTitleUnlock get() = t("باز کردن گاوصندوق", "Unlock vault")
    val pinTitleVerify get() = t("تأیید رمز فعلی", "Verify current PIN")
    val pinTitleChange get() = t("تغییر رمز گاوصندوق", "Change vault PIN")
    val pinNewLabel get() = t("رمز جدید (۴ تا ۸ رقم)", "New PIN (4–8 digits)")
    val pinConfirmLabel get() = t("تکرار رمز جدید", "Repeat new PIN")
    val pinCurrentLabel get() = t("رمز فعلی", "Current PIN")
    val pinLabel get() = t("رمز", "PIN")
    val pinTooShort get() = t("رمز باید بین ۴ تا ۸ رقم باشد", "PIN must be 4–8 digits")
    val pinMismatch get() = t("رمزها یکسان نیستند", "PINs do not match")
    val pinWrong get() = t("رمز اشتباه است", "Wrong PIN")
    val pinSetSuccess get() = t("رمز گاوصندوق تنظیم شد", "Vault PIN is set")
    val pinChangedSuccess get() = t("رمز گاوصندوق تغییر کرد", "Vault PIN changed")
    val pinOnlyDigits get() = t("فقط رقم وارد کنید", "Digits only")
    val confirmTitle get() = t("تأیید", "Confirm")

    // ------------------------------------------------------------------ settings
    val settingsTitle get() = t("تنظیمات", "Settings")
    val appearanceSection get() = t("ظاهر و زبان", "Appearance & language")
    val languageLabel get() = t("زبان", "Language")
    val persianLabel get() = "فارسی"
    val englishLabel get() = "English"
    val themeLabel get() = t("پوسته", "Theme")
    val themeDark get() = t("تیره", "Dark")
    val themeLight get() = t("روشن", "Light")
    val themeSystem get() = t("سیستم", "System")
    val downloadsSection get() = t("دانلود", "Downloads")
    val maxConcurrentLabel get() = t("حداکثر دانلود هم‌زمان", "Simultaneous downloads")
    val maxConcurrentHint get() = t("بین ۱ تا ۶ فایل به‌طور هم‌زمان دانلود می‌شوند.", "Download 1 to 6 files at the same time.")
    val defaultQualityLabel get() = t("کیفیت پیش‌فرض", "Default quality")
    val qualityBest get() = t("بهترین کیفیت", "Best quality")
    val quality1080 get() = "1080p"
    val quality720 get() = "720p"
    val quality480 get() = "480p"
    val qualityAudio get() = t("فقط صدا (MP3)", "Audio only (MP3)")
    val audioFormatLabel get() = t("قالب صوتی", "Audio format")
    val downloadFolderLabel get() = t("پوشهٔ دانلود", "Download folder")
    val changeFolder get() = t("تغییر پوشه", "Change folder")
    val defaultFolder get() = t("پوشهٔ پیش‌فرض", "Default folder")
    val androidFolderNote get() = t("فایل‌ها در حافظهٔ اختصاصی برنامه ذخیره می‌شوند؛ از کتابخانه می‌توانید آن‌ها را به گالری یا پوشهٔ دانلودها خروجی بگیرید.", "Files are saved in the app's own storage. Export them to Gallery / Downloads from the library.")
    val desktopFolderNote get() = t("فایل‌های نهایی در این پوشه ذخیره می‌شوند.", "Finished files are saved in this folder.")
    val engineSection get() = t("موتور استخراج (yt-dlp)", "Extraction engine (yt-dlp)")
    val ytDlpLabel get() = "yt-dlp"
    val ffmpegLabel get() = "FFmpeg"
    val statusReady get() = t("آماده", "Ready")
    val statusMissing get() = t("ناموجود", "Not available")
    val statusProvisioning get() = t("در حال آماده‌سازی…", "Preparing…")
    val updateYtDlp get() = t("به‌روزرسانی yt-dlp", "Update yt-dlp")
    val updatingYtDlp get() = t("در حال به‌روزرسانی…", "Updating…")
    val recheckTools get() = t("بررسی مجدد", "Check again")
    val ytDlpReadyHint get() = t("موتور اصلی دانلود از بیش از ۱۸۰۰ سایت پشتیبانی می‌کند.", "The main engine supports more than 1800 sites.")
    val ytDlpDesktopHint get() = t("در اولین اجرا، ابزارهای yt-dlp و FFmpeg به‌صورت خودکار در پوشهٔ داده‌های برنامه دانلود می‌شوند.", "On first run, yt-dlp and FFmpeg are downloaded automatically into the app data folder.")
    val ytDlpAndroidHint get() = t("Python، yt-dlp و FFmpeg به‌صورت داخلی در برنامه قرار دارند و به اینترنت جداگانه نیاز ندارند.", "Python, yt-dlp and FFmpeg are bundled inside the app and work offline.")
    val securitySection get() = t("امنیت", "Security")
    val vaultPinLabel get() = t("رمز گاوصندوق", "Vault PIN")
    val proxyLabel get() = t("پروکسی (اختیاری)", "Proxy (optional)")
    val proxyNone get() = t("بدون پروکسی", "No proxy")
    val proxyHint get() = t("آدرس پروکسی برای yt-dlp؛ مثلاً http://127.0.0.1:8080 یا socks5://127.0.0.1:1080. خالی بگذارید تا مستقیم وصل شود.", "Proxy address for yt-dlp, e.g. http://127.0.0.1:8080 or socks5://127.0.0.1:1080. Leave empty for a direct connection.")
    val vaultPinSetLabel get() = t("فعال است", "Enabled")
    val vaultPinNotSetLabel get() = t("تنظیم نشده", "Not set")
    val aboutSection get() = t("درباره", "About")
    val aboutText get() = t(
        "OneForAll Downloader یک دانلودر همه‌کاره برای اندروید، ویندوز و لینوکس است: مرورگر داخلی با شناسایی خودکار ویدیو، دانلودر بومی HTTP/HLS با قابلیت توقف و ادامه، موتور yt-dlp برای سایت‌های پیچیده، کتابخانه و پخش آفلاین و گاوصندوق رمزدار.",
        "OneForAll Downloader is an all-in-one downloader for Android, Windows and Linux: a built-in browser with automatic video detection, a native HTTP/HLS downloader with pause & resume, the yt-dlp engine for complex sites, an offline library & player and a PIN-protected vault.",
    )
    val versionTitle get() = t("نسخه", "Version")
    val openSourceNote get() = t("ساخته‌شده با Kotlin Multiplatform و Compose Multiplatform", "Built with Kotlin Multiplatform & Compose Multiplatform")

    // ------------------------------------------------------------------ messages
    val msgDownloadStarted get() = t("دانلود شروع شد", "Download started")
    val msgLinkDetected get() = t("لینک دریافت شد", "Link received")
    val msgInvalidUrl get() = t("آدرس معتبر نیست", "Invalid address")
    val msgYtDlpUnavailable get() = t("موتور yt-dlp هنوز آماده نیست؛ چند لحظه صبر کنید", "yt-dlp is still being prepared — try again in a moment")
    val msgCopyFailed get() = t("کپی ناموفق بود", "Copy failed")
    fun msgUpdated(message: String) = t("به‌روزرسانی انجام شد: $message", "Updated: $message")
    fun msgUpdateFailed(message: String) = t("به‌روزرسانی ناموفق بود: $message", "Update failed: $message")
    val msgAlreadyLatest get() = t("در حال حاضر جدیدترین نسخه نصب است", "Already up to date")
    val msgNoBrowser get() = t("مرورگر سیستم پیدا نشد", "No system browser found")
    val msgNoPlayer get() = t("پخش‌کننده‌ای برای این فایل پیدا نشد", "No player found for this file")

    // ------------------------------------------------------------------ reference-style UI
    val navTab get() = t("تب", "Tab")
    val navProgress get() = t("پیشرفت", "Progress")
    val navFinished get() = t("تکمیل‌شده", "Finished")
    val searchShort get() = t("جستجو", "Search")
    val searchOrTypeUrl get() = t("جستجو یا وارد کردن آدرس", "Search or Type URL")
    val typeAddressOrSearch get() = t("آدرس یا عبارت را وارد کنید", "Type address or search")
    val howToDownload get() = t("آموزش دانلود", "How to Download")
    val progressTitle get() = "PROGRESS"
    val finishedTitle get() = "FINISHED"
    val improveStability get() = t("بهبود پایداری دانلود", "Improve download stability")
    val noHistory get() = t("تاریخی وجود ندارد", "No history")
    val historyTitle get() = t("تاریخچه", "History")
    val noHistoryHint get() = t("صفحاتی که باز می‌کنید اینجا نمایش داده می‌شوند.", "Pages you open will appear here.")
    val recentlyUsed get() = t("سایت‌های اخیر", "Recently used websites")
    val menuNewTab get() = t("تب جدید", "New tab")
    val menuShare get() = t("اشتراک‌گذاری", "Share")
    val menuHistory get() = t("تاریخچه", "History")
    val menuCopyLink get() = t("کپی لینک", "Copy link")
    val menuBookmarks get() = t("نشان‌شده‌ها", "Bookmarks")
    val menuAddBookmark get() = t("افزودن به نشان‌شده‌ها", "Add bookmark")
    val menuRemoveBookmark get() = t("حذف از نشان‌شده‌ها", "Remove bookmark")
    val menuDesktopSite get() = t("سایت دسکتاپ", "Desktop site")
    val menuShareFriends get() = t("اشتراک‌گذاری با دوستان", "Share with friends")
    val menuScan get() = t("اسکن صفحه", "Scan page")
    val menuSettings get() = t("تنظیمات", "Settings")
    val home get() = t("خانه", "Home")
    val shareFriendsMessage get() = t("OneForAll Downloader — دانلود ویدیو از هر سایتی", "OneForAll Downloader — download videos from any site")
    val parsingUrl get() = t("در حال تجزیه آدرس", "Parsing URL")
    val waitingForWifi get() = t("در انتظار وای‌فای", "Waiting for Wi-Fi")
    val waitingWifiBanner get() = t("برای شروع دانلود به وای‌فای متصل شوید", "Connect to Wi-Fi to start downloads")
    val select get() = t("انتخاب", "Select")
    val selectAll get() = t("انتخاب همه", "Select all")
    val rename get() = t("تغییر نام", "Rename")
    val doneLabel get() = t("تمام", "Done")
    val qualitySection get() = t("کیفیت دانلود", "Download quality")
    val allQualities get() = t("همه کیفیت‌ها", "All qualities")
    val mergedWithAudio get() = t("ویدیو + صدا", "Video + audio")
    val withAudio get() = t("همراه با صدا", "With audio")
    val originalQuality get() = t("کیفیت اصلی", "Original quality")
    val convertedLabel get() = t("تبدیل‌شده با ffmpeg", "Converted with ffmpeg")
    fun qualityOptionCount(n: Int) = t("$n کیفیت", "$n qualities")
    fun audioOptionCount(n: Int) = t("$n گزینه صوتی", "$n audio options")
    val fileNameShort get() = t("نام فایل", "File name")
    val clearAll get() = t("پاک کردن همه", "Clear all")
    val historyCleared get() = t("تاریخچه پاک شد", "History cleared")
    val cacheCleared get() = t("حافظه نهان پاک شد", "Cache cleared")
    val cookiesCleared get() = t("کوکی‌ها پاک شدند", "Cookies cleared")
    val sortNewest get() = t("جدیدترین", "Newest first")
    val sortOldest get() = t("قدیمی‌ترین", "Oldest first")
    val sortName get() = t("نام (الفبا)", "Name (A–Z)")
    val vaultSection get() = t("گاوصندوق", "Vault")
    val settingsDownloadSection get() = t("دانلود", "Download")
    val settingsBrowserSection get() = t("مرورگر", "Browser")
    val settingsGeneralSection get() = t("تنظیمات عمومی", "General Settings")
    val settingsEngineSection get() = t("موتور و ابزارها", "Engine & tools")
    val settingsHelpSection get() = t("راهنما", "Help")
    val downloadLocationLabel get() = t("محل ذخیره", "Download location")
    val wifiOnlyLabel get() = t("دانلود فقط با وای‌فای", "Download with Wi-Fi Only")
    val blockAdsLabel get() = t("مسدودسازی تبلیغات", "Block ads")
    val recentSitesLabel get() = t("سایت‌های اخیراً استفاده‌شده", "Recently used websites")
    val searchEngineLabel get() = t("موتور جستجو", "Search engine")
    val clearCacheLabel get() = t("پاک کردن حافظه نهان", "Clear cache")
    val clearBrowserHistoryLabel get() = t("پاک کردن تاریخچه مرور", "Clear browser history")
    val clearCookiesLabel get() = t("پاک کردن کوکی‌ها", "Clear cookies")
    val languageOptionsLabel get() = t("تنظیمات زبان", "Language options")
    val defaultLabel get() = t("پیش‌فرض", "Default")
    val syncToGalleryLabel get() = t("همگام‌سازی با گالری", "Sync to gallery")
    val feedbackLabel get() = t("بازخورد", "Feedback")
    val privacyPolicyLabel get() = t("سیاست حفظ حریم خصوصی", "Privacy policy")
    val aboutLabel get() = t("درباره ما", "About us")
    val telegramChannelLabel get() = t("کانال تلگرام", "Telegram channel")
    val contactDeveloperLabel get() = t("ارتباط با سازنده", "Contact developer")
    val openLinkLabel get() = t("باز کردن", "Open")
    val languageChooseTitle get() = t("زبان برنامه را انتخاب کنید", "Choose your language")
    val languageChooseHint get() = t(
        "برای ادامه فارسی یا English را انتخاب کنید. زبان را بعداً هم می‌توانید از تنظیمات تغییر دهید.",
        "Choose فارسی or English to continue. You can change the language later in Settings.",
    )
    val introShowAgainLabel get() = t("معرفی برنامه و حمایت از پروژه", "About the app & support the project")
    val introTitle get() = "OneForAll Downloader"
    val introSubtitle get() = t("دانلودر همه‌کارهٔ ویدیو برای اندروید، ویندوز و لینوکس", "The all-in-one video downloader for Android, Windows & Linux")
    val introDescription get() = t(
        "از هر سایتی که ویدیو دارد دانلود کنید — از یوتیوب، اینستاگرام، توییتر/X، دیلی‌موشن، ساندکلاد و آپارات تا صفحات معمولی وب. همهٔ کیفیت‌ها و فرمت‌ها با حجم و جزئیات کامل نمایش داده می‌شوند تا دقیقاً همان چیزی را که می‌خواهید دانلود کنید.",
        "Download videos from any site that has video — YouTube, Instagram, Twitter/X, Dailymotion, SoundCloud, Aparat and ordinary web pages alike. Every available quality and format is listed with its size and details so you download exactly what you want.",
    )
    val introFeature1 get() = t("مرورگر داخلی با شناسایی خودکار ویدیو از هر سایت", "Built-in browser that auto-detects video on any site")
    val introFeature2 get() = t("نمایش همهٔ کیفیت‌ها و صداها با حجم و انتخاب دقیق", "Every video & audio quality listed with size and exact selection")
    val introFeature3 get() = t("دانلود HTTP و HLS با توقف، ادامه و ادغام با FFmpeg", "HTTP & HLS downloads with pause, resume and FFmpeg merging")
    val introFeature4 get() = t("موتور yt-dlp برای یوتیوب و صدها سایت معروف", "yt-dlp engine for YouTube and hundreds of popular sites")
    val introFeature5 get() = t("کتابخانه، پخش آفلاین و گاوصندوق رمزدار", "Offline library, player and PIN-protected vault")
    val introSupportTitle get() = t("از پروژه حمایت کنید", "Support the project")
    val introSupportText get() = t(
        "این برنامه رایگان و متن‌باز است. با ستاره دادن در گیت‌هاب، عضویت در کانال تلگرام و معرفی به دوستانتان از ادامهٔ توسعهٔ آن حمایت کنید.",
        "This app is free and open source. Support its development by starring it on GitHub, joining the Telegram channel and sharing it with friends.",
    )
    val introStarLabel get() = t("ستاره در گیت‌هاب", "Star on GitHub")
    val introChannelLabel get() = t("کانال تلگرام", "Telegram channel")
    val introSupportLabel get() = t("پشتیبانی (ربات تلگرام)", "Support (Telegram bot)")
    val introStartLabel get() = t("شروع کنید", "Get Started")
    val onLabel get() = t("روشن", "On")
    val offLabel get() = t("خاموش", "Off")
    val languageDialogTitle get() = t("زبان", "Language")
    val themeDialogTitle get() = t("پوسته", "Theme")
    val feedbackMessage get() = t(
        "نظر، پیشنهاد یا مشکلی دارید؟ از راه‌های زیر با ما در ارتباط باشید:\n\nارتباط با سازنده (تلگرام): t.me/OneForAllHubBot\nکانال رسمی تلگرام: t.me/OneForAllHub",
        "Have feedback, a suggestion or found a bug? Reach us here:\n\nDeveloper Telegram: t.me/OneForAllHubBot\nOfficial Telegram channel: t.me/OneForAllHub",
    )
    val privacyPolicyText get() = t(
        "OneForAll Downloader هیچ اطلاعات شخصی شما را جمع‌آوری یا به سرورهای بیرونی ارسال نمی‌کند. تنظیمات، تاریخچهٔ مرور، نشان‌شده‌ها و فایل‌های دانلودشده فقط روی دستگاه شما ذخیره می‌شوند و گاوصندوق با رمز عددی محافظت می‌شود.",
        "OneForAll Downloader does not collect or send any personal data to external servers. Settings, browsing history, bookmarks and downloaded files stay on your device, and the vault is protected by your PIN.",
    )
    val tutorialGoToTitle get() = t("به وب‌سایت بروید", "Go to website")
    val tutorialGoToHighlight get() = t("وب‌سایت", "website")
    val tutorialPlayTitle get() = t("ویدیو را پیدا و پخش کنید", "Find and play the video")
    val tutorialPlayHighlight get() = t("پخش کنید", "play")
    val tutorialTapTitle get() = t("دکمه قرمز را بزنید", "Tap the red button")
    val tutorialTapHighlight get() = t("دکمه قرمز", "red button")
    val tutorialPickTitle get() = t("کیفیت را انتخاب و دانلود کنید", "Pick quality & download")
    val tutorialPickHighlight get() = t("کیفیت", "quality")
    val tutorialNext get() = t("بعدی", "NEXT")
    val tutorialDone get() = t("شروع کنید", "GET STARTED")
    val tutorialClose get() = t("بستن", "Close")
    val tutorialMockUrl get() = t("آدرس یا جستجو", "Type address or search")
    val tutorialMockAudio get() = t("فقط صدا", "Audio only")
    fun searchEngineName(value: String): String = when (value) {
        "bing" -> "Bing"
        "duckduckgo" -> "DuckDuckGo"
        else -> "Google"
    }

    // ------------------------------------------------------------------ misc
    fun statusLabel(status: TaskStatus): String = when (status) {
        TaskStatus.QUEUED -> queuedStatus
        TaskStatus.RUNNING -> runningStatus
        TaskStatus.PAUSED -> pausedStatus
        TaskStatus.COMPLETED -> completedStatus
        TaskStatus.FAILED -> failedStatus
    }

    fun filesCount(n: Int) = t("$n فایل", "$n files")
}

/** Official contact links shown in Settings → Help / About us / intro. */
object AppLinks {
    const val TELEGRAM_BOT = "https://t.me/OneForAllHubBot"
    const val TELEGRAM_CHANNEL = "https://t.me/OneForAllHub"
    const val TELEGRAM_BOT_DISPLAY = "t.me/OneForAllHubBot"
    const val TELEGRAM_CHANNEL_DISPLAY = "t.me/OneForAllHub"
    const val GITHUB_REPO = "https://github.com/OneForAllHub/OneForAll-Downloader"
    const val GITHUB_REPO_DISPLAY = "github.com/OneForAllHub/OneForAll-Downloader"
    const val GITHUB_STAR_URL = "https://github.com/OneForAllHub/OneForAll-Downloader/stargazers"
}
