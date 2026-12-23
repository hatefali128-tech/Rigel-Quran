package ir.fena.rigel_quran

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.content.res.ColorStateList
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewParent
import android.widget.*
import androidx.fragment.app.FragmentActivity
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

class VerseDetailActivity : FragmentActivity() {

    // ============== state ==============
    private var surahId = 0
    private var surahName = ""
    private var verseNumber = 0
    private var totalVerses = 0

    private var allSurahs = listOf<Surah>()
    private var currentSurahVerses = listOf<String>()
    private var translationList = listOf<TranslationParser.TranslationSurah>()
    private var currentTranslationVerses = listOf<String>()

    private var mediaPlayer: MediaPlayer? = null
    private var currentQari = "af"
    private val qariList = listOf("sh", "af", "pa", "mi")
    private val qariNames = listOf("Shatri", "Afasy", "Parhizgar", "Minshawi")
    private val qariEmojis = listOf("🎙️", "🎤", "🎧", "🎵")
    private var isPlayingAudio = false
    private var designLocked = false
    private var design = -1           // طرحِ روی صفحه
    private var lockedDesign = 0
    private var designOffset = 0      // با دکمهٔ 🎨 جلو می‌رود
    private var wantPlaying = false   // کاربر پخش پیوسته می‌خواهد
    private var translationEnabled = true

    private var isAutoAdvancing = false

    private var repeatCount = 0
    private var remainingRepeats = 0
    private val repeatOptions = intArrayOf(0, 1, 2, 3, 5)
    private var isNewVerse = true

    private var playbackSpeed = 1.0f
    private val speedOptions = floatArrayOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
    private val speedLabels = arrayOf("0.25x", "0.5x", "0.75x", "1x", "1.25x", "1.5x", "1.75x", "2x")

    private var playRequestId = 0
    private val downloadLocks = mutableMapOf<String, Any>()
    private val lock = Any()

    // ============== ترجمهٔ پویا ==============
    private var selectedLangCode: String = "fa"
    private val translationCache = ConcurrentHashMap<String, String>()
    private val translationExecutor = Executors.newFixedThreadPool(8)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var displayRequestId = 0
    @Volatile private var prefetchGeneration = 0
    private var googleUnavailableShown = false

    // ============== انتخاب سرور ==============
    private val serverWaitExecutor = Executors.newSingleThreadExecutor()

    // ============== ظاهر ==============
    private var effectMode = 0
    private val effectNames = listOf("Auto", "Fade", "Rise", "Slide", "Zoom", "Off")
    private var fontPaths = listOf<String>()      // فایل‌های فونت داخل assets ، و "" یعنی فونت سیستم
    private var fontIndex = 0
    private var textStyle = 0
    private var arabicFont: Typeface = Typeface.SERIF
    private var scheme = SmartColors.at(0)
    private var colorAnimator: ValueAnimator? = null

    private lateinit var prefs: SharedPreferences
    private lateinit var rootView: FrameLayout
    private lateinit var verseView: SmartVerseView
    private lateinit var patternView: PatternView
    private lateinit var btnPrev: Button
    private lateinit var btnPlayPause: Button
    private lateinit var btnNext: Button
    private lateinit var btnQari: Button
    private lateinit var btnTheme: Button
    private lateinit var btnLock: Button
    private lateinit var btnRepeat: Button
    private lateinit var btnSpeed: Button
    private lateinit var btnTranslation: Button
    private lateinit var btnEffect: Button
    private lateinit var btnFont: Button
    private lateinit var btnStyle: Button
    private lateinit var controlsLayout: LinearLayout

    // ==================================================================
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        prefs = getSharedPreferences("quran_settings", MODE_PRIVATE)
        loadSettings()

        surahId = intent.getIntExtra("SURAH_ID", 0)
        surahName = intent.getStringExtra("SURAH_NAME") ?: ""
        verseNumber = intent.getIntExtra("VERSE_NUMBER", 0)
        totalVerses = intent.getIntExtra("VERSE_COUNT", 0)

        allSurahs = try { QuranParser.parse(resources) } catch (_: Exception) { emptyList() }
        currentSurahVerses = allSurahs.find { it.chapterId == surahId }?.verses?.map { it.text } ?: emptyList()

        translationList = try {
            val cachedTranslation = File(cacheDir, "translation.xml")
            if (cachedTranslation.exists() && cachedTranslation.length() > 0)
                TranslationParser.parseFromFile(cachedTranslation)
            else TranslationParser.parse(resources)
        } catch (_: Exception) { emptyList() }
        currentTranslationVerses = translationList.find { it.index == surahId }?.verses ?: emptyList()

        // شروع تست سرور در پس‌زمینه — بلافاصله پس از ساخت UI
        Thread {
            ServerSelector.ensureSelected()
        }.apply { isDaemon = true }.start()

        buildUI()
        updateVerseDisplay()
        prefetchNextVerses()
        playAudio()
    }

    // ==================================================================
    private fun loadSettings() {
        currentQari = prefs.getString("qari", "af") ?: "af"
        repeatCount = prefs.getInt("repeat", 0)
        designLocked = prefs.getBoolean("design_locked", false)
        lockedDesign = prefs.getInt("design", 0)
        designOffset = prefs.getInt("design_offset", 0)
        scheme = SmartColors.at(lockedDesign)
        playbackSpeed = prefs.getFloat("speed", 1.0f)
        translationEnabled = prefs.getBoolean("translation", false)
        selectedLangCode = prefs.getString("lang", "en") ?: "en"
        if (TranslationLanguage.ALL.none { it.code == selectedLangCode }) selectedLangCode = "en"
        effectMode = prefs.getInt("effect", 0).coerceIn(0, effectNames.lastIndex)
        textStyle = prefs.getInt("text_style", 0).coerceIn(0, TextStyles.count - 1)
        loadFonts()
    }

    private fun saveSettings() {
        prefs.edit()
            .putString("qari", currentQari).putInt("repeat", repeatCount)
            .putBoolean("design_locked", designLocked).putInt("design", lockedDesign)
            .putInt("design_offset", designOffset)
            .putFloat("speed", playbackSpeed)
            .putBoolean("translation", translationEnabled)
            .putString("lang", selectedLangCode)
            .putInt("effect", effectMode)
            .putInt("text_style", textStyle)
            .putString("font", fontPaths.getOrElse(fontIndex) { "" }).apply()
    }

    private fun updateButtonTexts() {
        val qi = qariList.indexOf(currentQari).let { if (it >= 0) it else 0 }
        btnQari.text = "${qariEmojis[qi]} ${qariNames[qi]}"
        updateDesignButtons()
        btnRepeat.text = if (repeatCount == 0) "🔁 0" else "🔁 $repeatCount"
        val si = speedOptions.indexOfFirst { it == playbackSpeed }.let { if (it >= 0) it else 3 }
        btnSpeed.text = "🏃‍♂️ ${speedLabels[si]}"
        btnTranslation.text = if (translationEnabled) {
            val lang = TranslationLanguage.ALL.firstOrNull { it.code == selectedLangCode }
                ?: TranslationLanguage.ALL[0]
            "🔤 ${lang.flag} ${lang.name}"
        } else "🔤 Translation Off"
        btnEffect.text = "✨ ${effectNames[effectMode]}"
        btnFont.text = "🅰️ ${fontName()}"
        btnStyle.text = "🖋️ Style ${textStyle + 1}"
    }

    // ============== فونت ==============
    private fun loadFonts() {
        val found = mutableListOf<String>()
        fun scan(dir: String) {
            for (name in assets.list(dir).orEmpty()) {
                val path = if (dir.isEmpty()) name else "$dir/$name"
                val low = name.lowercase()
                if (low.endsWith(".ttf") || low.endsWith(".otf")) found.add(path)
                else if (!name.contains('.') && dir.count { it == '/' } < 2) scan(path)
            }
        }
        try { scan("") } catch (_: Exception) {}
        fun isDefault(p: String) = p.substringAfterLast('/').lowercase().let { n ->
            listOf("sharzad", "shahrzad", "scheherazade").any { it in n }
        }
        found.sortBy { if (isDefault(it)) 0 else 1 }
        fontPaths = found + ""
        // بار اول بعد از به‌روزرسانی، فونتِ ذخیره‌شدهٔ قبلی کنار گذاشته می‌شود
        val useDefault = !prefs.getBoolean("sharzad_default", false) && found.any { isDefault(it) }
        if (useDefault) prefs.edit().putBoolean("sharzad_default", true).remove("font").apply()
        val saved = if (useDefault) null else prefs.getString("font", null)
        fontIndex = fontPaths.indexOf(saved).let { if (it >= 0) it else 0 }
        applyFont()
        if (found.none { isDefault(it) })
            Toast.makeText(this, "Sharzad font not found: copy it to assets/fonts", Toast.LENGTH_LONG).show()
    }

    private fun applyFont() {
        val path = fontPaths.getOrElse(fontIndex) { "" }
        arabicFont = if (path.isEmpty()) Typeface.SERIF
        else try { Typeface.createFromAsset(assets, path) } catch (_: Exception) { Typeface.SERIF }
    }

    private fun fontName(): String {
        val path = fontPaths.getOrElse(fontIndex) { "" }
        return if (path.isEmpty()) "System" else path.substringAfterLast('/').substringBeforeLast('.')
    }

    private fun chooseFont() {
        val cache = HashMap<Int, Typeface>()
        fun face(i: Int) = cache.getOrPut(i) {
            try { Typeface.createFromAsset(assets, fontPaths[i]) } catch (_: Exception) { Typeface.SERIF }
        }
        val color = TextStyles.palette(textStyle, scheme)[0]
        showSamplePicker(this, "Font", fontPaths.size, fontIndex, scheme.background, { i ->
            val name = if (fontPaths[i].isEmpty()) "System"
                else fontPaths[i].substringAfterLast('/').substringBeforeLast('.')
            Triple(name, face(i), textStyle to color)
        }) { i ->
            fontIndex = i
            applyFont()
            btnFont.text = "🅰️ ${fontName()}"
            verseView.setFonts(arabicFont, translationFont())
            saveSettings()
        }
    }

    private fun chooseStyle() {
        showSamplePicker(this, "Text style", TextStyles.count, textStyle, scheme.background, { i ->
            Triple("${i + 1}. ${TextStyles.name(i)}", arabicFont, i to TextStyles.palette(i, scheme)[0])
        }) { i ->
            textStyle = i
            verseView.setStyle(i)
            btnStyle.text = "🖋️ Style ${i + 1}"
            saveSettings()
        }
    }

    private fun translationFont(): Typeface {
        val rtl = TranslationLanguage.ALL.firstOrNull { it.code == selectedLangCode }?.isRtl == true
        return if (rtl) arabicFont else Typeface.SANS_SERIF
    }

    // ============== رابط کاربری (کاملاً بومی، بدون WebView) ==============
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    private fun buildUI() {
        rootView = FrameLayout(this).apply {
            setBackgroundColor(scheme.background)
            isFocusable = true
            isFocusableInTouchMode = true
        }
        window.setBackgroundDrawable(null)   // جلوگیری از رنگ‌آمیزی دوبارهٔ صفحه

        patternView = PatternView(this)
        rootView.addView(patternView, FrameLayout.LayoutParams(-1, -1))

        verseView = SmartVerseView(this)
        verseView.setFonts(arabicFont, translationFont())
        verseView.setColors(scheme)
        verseView.setStyle(textStyle)
        rootView.addView(verseView, FrameLayout.LayoutParams(-1, -1))

        controlsLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(8), dp(8))
        }

        btnPrev = createControlButton("⏮️")
        btnPlayPause = createControlButton("▶️")
        btnNext = createControlButton("⏭️")
        btnQari = createControlButton("🎤 Shatri")
        btnTheme = createControlButton("🎨")
        btnLock = createControlButton("🔓")
        btnRepeat = createControlButton("🔁 0")
        btnSpeed = createControlButton("🏃‍♂️ 1x")
        btnTranslation = createControlButton("🔤 Translation")
        btnEffect = createControlButton("✨ Auto")
        btnFont = createControlButton("🅰️ Font")
        btnStyle = createControlButton("🖋️ Style")

        listOf(btnPrev, btnPlayPause, btnNext, btnQari, btnTheme, btnLock, btnRepeat,
            btnSpeed, btnTranslation, btnEffect, btnFont, btnStyle).forEach { controlsLayout.addView(it) }

        val scroller = HorizontalScrollView(this).apply {
            isFillViewport = true
            isFocusable = false
            isHorizontalScrollBarEnabled = false
            addView(controlsLayout)
        }
        rootView.addView(scroller, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        setContentView(rootView)

        btnPrev.setOnClickListener { navigate(-1) }
        btnNext.setOnClickListener { navigate(1) }
        btnPlayPause.setOnClickListener { togglePlayPause() }
        btnQari.setOnClickListener { cycleQari() }
        btnTheme.setOnClickListener { cycleTheme() }
        btnLock.setOnClickListener { toggleLock() }
        btnRepeat.setOnClickListener { cycleRepeat() }
        btnSpeed.setOnClickListener { cycleSpeed() }
        btnTranslation.setOnClickListener { launchLanguageSelector() }
        btnEffect.setOnClickListener { cycleEffect() }
        btnFont.setOnClickListener { chooseFont() }
        btnStyle.setOnClickListener { chooseStyle() }

        updateButtonTexts()
        rootView.requestFocus()
    }

    private fun createControlButton(text: String): Button = Button(this).apply {
        this.text = text
        textSize = 13f
        isAllCaps = false
        setTextColor(ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_focused), intArrayOf()),
            intArrayOf(Color.BLACK, Color.WHITE)
        ))
        gravity = Gravity.CENTER
        isFocusable = true
        isFocusableInTouchMode = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) stateListAnimator = null
        fun pill(color: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(30).toFloat() }
        background = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused), pill(Color.WHITE))
            addState(intArrayOf(), pill(Color.argb(120, 0, 0, 0)))
        }
        minWidth = 0
        minimumWidth = 0
        setPadding(dp(12), dp(4), dp(12), dp(4))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(dp(3), 0, dp(3), 0) }
    }

    // ============== رنگ و افکت ==============
    private fun updateDesignButtons() {
        btnTheme.text = "🎨 #${design.coerceAtLeast(0)}"
        btnLock.text = if (designLocked) "🔒 Locked" else "🔓 Lock"
    }

    /** هر ۱۰ آیه (و اول هر سوره) یک طرح تازه؛ با قفل، همان طرح می‌ماند */
    private fun wantedDesign(): Int = if (designLocked) lockedDesign else
        Math.floorMod((surahId * 100 + (verseNumber - 1) / 10) * 48271 + designOffset * 7919, 1_000_000)

    private fun refreshColor() {
        val wanted = wantedDesign()
        if (wanted == design) return
        val animate = design >= 0
        design = wanted
        val from = scheme.background
        scheme = SmartColors.at(design)
        verseView.setColors(scheme)
        patternView.show(design, scheme)
        updateDesignButtons()
        colorAnimator?.cancel()
        if (!animate) { rootView.setBackgroundColor(scheme.background); return }
        colorAnimator = ValueAnimator.ofObject(ArgbEvaluator(), from, scheme.background).apply {
            duration = 300
            addUpdateListener { rootView.setBackgroundColor(it.animatedValue as Int) }
            start()
        }
        patternView.alpha = 0f
        patternView.animate().alpha(1f).setDuration(500).start()
    }

    private fun toggleLock() {
        designLocked = !designLocked
        if (designLocked) lockedDesign = design
        refreshColor()
        updateDesignButtons()
        saveSettings()
    }

    /** افکت روی کل متن (نه کلمه به کلمه)؛ فقط alpha و جابه‌جایی روی GPU */
    private fun playEffect() {
        val v = verseView
        v.animate().cancel()
        v.alpha = 1f; v.translationX = 0f; v.translationY = 0f; v.scaleX = 1f; v.scaleY = 1f
        val kind = if (effectMode == 0) (1..4).random() else effectMode
        if (kind == 5) return
        v.alpha = 0f
        when (kind) {
            2 -> v.translationY = dp(24).toFloat()
            3 -> v.translationX = dp(40).toFloat()
            4 -> { v.scaleX = 0.96f; v.scaleY = 0.96f }
        }
        v.animate().alpha(1f).translationX(0f).translationY(0f).scaleX(1f).scaleY(1f)
            .setDuration(260).withLayer().start()
    }

    private fun setControlsVisibility(visible: Boolean) {
        controlsLayout.visibility = if (visible) View.VISIBLE else View.GONE
        verseView.reserveControls(visible)   // وقتی دکمه‌ها نیستند متن تمام‌صفحه می‌شود
    }

    // ==================================================================
    private fun navigate(delta: Int) {
        var newSurahId = surahId
        var newVerse = verseNumber + delta
        if (newVerse < 1) {
            if (newSurahId > 1) {
                newSurahId--
                newVerse = allSurahs.find { it.chapterId == newSurahId }?.verses?.size ?: 1
            } else {
                newSurahId = 114
                newVerse = allSurahs.find { it.chapterId == 114 }?.verses?.size ?: 1
            }
        } else if (newVerse > totalVerses) {
            if (newSurahId < 114) { newSurahId++; newVerse = 1 }
            else { newSurahId = 1; newVerse = 1 }
        }
        val target = allSurahs.find { it.chapterId == newSurahId } ?: return
        surahId = newSurahId
        surahName = target.chapterName
        totalVerses = target.verses.size
        currentSurahVerses = target.verses.map { it.text }
        currentTranslationVerses = translationList.find { it.index == surahId }?.verses ?: emptyList()
        verseNumber = newVerse
        isNewVerse = true
        updateVerseDisplay()
        prefetchNextVerses()
        if (wantPlaying) playAudio()
    }

    // ==================================================================
    private fun updateVerseDisplay() {
        displayRequestId++
        val myId = displayRequestId
        val verseText = currentSurahVerses.getOrNull(verseNumber - 1) ?: ""
        val bismillah = if (verseNumber == 1 && surahId != 1 && surahId != 9)
            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ" else ""
        val info = "Surah $surahName – Verse $verseNumber of $totalVerses"
        val persian = currentTranslationVerses.getOrNull(verseNumber - 1) ?: ""

        val ready: String? = when {
            !translationEnabled -> ""
            selectedLangCode == "fa" -> persian
            else -> translationCache[translationKey(surahId, verseNumber, selectedLangCode)]
        }

        btnPrev.isEnabled = !(surahId == 1 && verseNumber == 1)
        btnNext.isEnabled = !(surahId == 114 && verseNumber == totalVerses)
        stopAudio(showControls = !isAutoAdvancing)

        refreshColor()
        verseView.setFonts(arabicFont, translationFont())
        // تا رسیدن ترجمه، جای آن با متن فارسی (نامرئی) رزرو می‌شود تا متن نپرد
        verseView.setContent(info, bismillah, verseText, ready ?: persian, ready != null)
        playEffect()

        if (translationEnabled && selectedLangCode != "fa") {
            // مقادیر همین‌جا ثابت می‌شوند تا با رفتن به آیهٔ بعد، ترجمه اشتباه ذخیره نشود
            val s = surahId; val v = verseNumber; val lang = selectedLangCode
            translationExecutor.execute {
                if (ready == null) {
                    val tr = getTranslationSync(s, v, lang, persian)
                    mainHandler.post {
                        if (myId == displayRequestId && !isFinishing && !isDestroyed)
                            verseView.setTranslation(tr)
                    }
                }
                mainHandler.post {
                    if (myId == displayRequestId && !isDestroyed) prefetchTranslationsAhead()
                }
            }
        }
    }

    // ==================================================================
    // ============== ترجمه ==============
    // ==================================================================
    private fun translationKey(s: Int, v: Int, lang: String) = "${s}_${v}_${lang}"

    private fun fetchGoogleTranslationSync(verseText: String, targetLang: String, maxAttempts: Int = 5): String? {
        if (verseText.isEmpty()) return null
        val encoded = try { URLEncoder.encode(verseText, "UTF-8") } catch (_: Exception) { return null }
        val urlStr = "https://translate.googleapis.com/translate_a/single" +
                "?client=gtx&sl=fa&tl=${targetLang}&dt=t&q=${encoded}"
        var lastErr: String? = null
        for (attempt in 0 until maxAttempts) {
            var conn: HttpURLConnection? = null
            try {
                conn = URL(urlStr).openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 12000
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 QuranTV")
                if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val arr = JSONArray(body)
                    val sentences = arr.optJSONArray(0)
                    if (sentences != null) {
                        val sb = StringBuilder()
                        for (i in 0 until sentences.length()) {
                            val part = sentences.optJSONArray(i) ?: continue
                            val tr = part.optString(0, "")
                            if (tr.isNotEmpty()) {
                                if (sb.isNotEmpty()) sb.append(' ')
                                sb.append(tr)
                            }
                        }
                        if (sb.isNotEmpty()) return sb.toString()
                    }
                } else lastErr = "HTTP ${conn.responseCode}"
            } catch (e: Exception) { lastErr = e.message }
            finally { try { conn?.disconnect() } catch (_: Exception) {} }
            if (attempt < maxAttempts - 1) {
                try { Thread.sleep(500L * (attempt + 1)) } catch (_: InterruptedException) { return null }
            }
        }
        android.util.Log.w("TranslationDL", "Google failed for '$targetLang' after $maxAttempts: $lastErr")
        return null
    }

    private fun getTranslationSync(s: Int, v: Int, lang: String, persianText: String): String {
        if (persianText.isEmpty()) return ""
        val key = translationKey(s, v, lang)
        translationCache[key]?.let { return it }
        val tr = fetchGoogleTranslationSync(persianText, lang)
        if (tr != null) { translationCache[key] = tr; return tr }
        if (!googleUnavailableShown) {
            googleUnavailableShown = true
            mainHandler.post {
                if (!isFinishing && !isDestroyed)
                    Toast.makeText(this, "Google Translate is unavailable", Toast.LENGTH_LONG).show()
            }
        }
        return ""
    }

    private fun prefetchTranslationsAhead() {
        if (selectedLangCode == "fa" || !translationEnabled) return
        prefetchGeneration++
        val myGen = prefetchGeneration
        val lang = selectedLangCode
        val startSurah = surahId
        val startVerse = verseNumber

        translationExecutor.execute {
            var s = startSurah
            var v = startVerse
            var count = 0
            while (count < 10) {
                if (myGen != prefetchGeneration) return@execute
                v++
                val surahData = allSurahs.find { it.chapterId == s } ?: return@execute
                if (v > surahData.verses.size) {
                    if (s < 114) { s++; v = 1; continue } else return@execute
                }
                val text = translationList.find { it.index == s }?.verses?.getOrNull(v - 1) ?: return@execute
                if (text.isEmpty()) return@execute
                val key = translationKey(s, v, lang)
                if (!translationCache.containsKey(key)) {
                    val tr = fetchGoogleTranslationSync(text, lang, maxAttempts = 3)
                    if (myGen != prefetchGeneration) return@execute
                    if (tr != null) translationCache[key] = tr
                }
                try { Thread.sleep(200) } catch (_: InterruptedException) { return@execute }
                count++
            }
        }
    }

    // ==================================================================
    private fun launchLanguageSelector() {
        val intent = android.content.Intent(this, TranslationSelectActivity::class.java).apply {
            putExtra("current_lang", selectedLangCode)
            putExtra("translation_enabled", translationEnabled)
        }
        startActivityForResult(intent, REQ_LANG)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_LANG && resultCode == RESULT_OK && data != null) {
            translationEnabled = data.getBooleanExtra("translation_enabled", translationEnabled)
            val newLang = data.getStringExtra("lang_code") ?: selectedLangCode
            if (newLang != selectedLangCode) {
                selectedLangCode = newLang
                googleUnavailableShown = false
            }
            updateButtonTexts()
            updateVerseDisplay()
            saveSettings()
        }
    }

    private fun cycleQari() {
        val i = qariList.indexOf(currentQari).let { if (it >= 0) it else 0 }
        val n = (i + 1) % qariList.size
        currentQari = qariList[n]
        btnQari.text = "${qariEmojis[n]} ${qariNames[n]}"
        prefetchNextVerses()
        saveSettings()
    }

    private fun cycleTheme() {
        if (designLocked) lockedDesign = (0 until 1_000_000).random() else designOffset++
        refreshColor()
        saveSettings()
    }

    private fun cycleRepeat() {
        val i = repeatOptions.indexOf(repeatCount).let { if (it >= 0) it else 0 }
        repeatCount = repeatOptions[(i + 1) % repeatOptions.size]
        btnRepeat.text = if (repeatCount == 0) "🔁 0" else "🔁 $repeatCount"
        saveSettings()
    }

    private fun cycleSpeed() {
        val i = speedOptions.indexOfFirst { it == playbackSpeed }.let { if (it >= 0) it else 3 }
        playbackSpeed = speedOptions[(i + 1) % speedOptions.size]
        btnSpeed.text = "🏃‍♂️ ${speedLabels[(i + 1) % speedOptions.size]}"
        if (isPlayingAudio) mediaPlayer?.let { applySpeed(it) }
        saveSettings()
    }

    private fun cycleEffect() {
        effectMode = (effectMode + 1) % effectNames.size
        btnEffect.text = "✨ ${effectNames[effectMode]}"
        playEffect()
        saveSettings()
    }

    // ==================================================================
    // ============== صوت + انتخاب سرور ==============
    // ==================================================================

    /**
     * قبل از هر پخش، مطمئن می‌شویم که سرور انتخاب شده است.
     * اگر انتخاب انجام شده باشد، بلافاصله onReady صدا زده می‌شود؛ در غیر این صورت
     * در پس‌زمینه صبر می‌کنیم.
     */
    private fun ensureServerReady(onReady: () -> Unit) {
        if (ServerSelector.primary() != null) { onReady(); return }
        serverWaitExecutor.execute {
            ServerSelector.ensureSelected()
            mainHandler.post {
                if (!isFinishing && !isDestroyed) onReady()
            }
        }
    }

    private fun togglePlayPause() {
        if (isPlayingAudio) { pauseAudio(); setControlsVisibility(true) }
        else { if (!resumeAudio()) playAudio(); setControlsVisibility(false) }
    }

    /** ادامهٔ همان آیه از جایی که مکث شده */
    private fun resumeAudio(): Boolean {
        val player = mediaPlayer ?: return false
        return try {
            player.start()
            applySpeed(player)
            wantPlaying = true
            isPlayingAudio = true
            btnPlayPause.text = "⏸️"
            true
        } catch (_: Exception) { false }
    }

    private fun applySpeed(player: MediaPlayer) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try { player.playbackParams = player.playbackParams.setSpeed(playbackSpeed) } catch (_: Exception) {}
        }
    }

    private fun playAudio() {
        wantPlaying = true
        playRequestId++
        val req = playRequestId
        if (isNewVerse) { remainingRepeats = repeatCount; isNewVerse = false }

        ensureServerReady {
            if (req != playRequestId || isFinishing || isDestroyed) return@ensureServerReady
            if (ServerSelector.primary() == null) {
                Toast.makeText(this, "No download server available", Toast.LENGTH_LONG).show()
                return@ensureServerReady
            }
            if (verseNumber == 1 && surahId != 1 && surahId != 9) {
                playBismillahThenVerse(req)
            } else {
                playCurrentVerseAudio(req)
            }
        }
    }

    private fun playBismillahThenVerse(requestId: Int, hasRetried: Boolean = false) {
        if (requestId != playRequestId) return
        val fileName = "bismillah.mp3"
        val localFile = File(cacheDir, "audio/$currentQari/$fileName")
        fun playIt() {
            startAudioPlayback(localFile, requestId,
                onCorrupt = {
                    if (!hasRetried) playBismillahThenVerse(requestId, true)
                    else playCurrentVerseAudio(requestId)
                }
            ) { playCurrentVerseAudio(requestId) }
        }
        if (localFile.exists() && localFile.length() > 0) { playIt(); return }
        downloadAudioFromServers("/$currentQari/$fileName", localFile,
            onSuccess = { if (requestId == playRequestId) playIt() },
            onFailure = { if (requestId == playRequestId) playCurrentVerseAudio(requestId) })
    }

    private fun playCurrentVerseAudio(requestId: Int, hasRetried: Boolean = false) {
        if (requestId != playRequestId) return
        val surahStr = surahId.toString().padStart(3, '0')
        val verseStr = verseNumber.toString().padStart(3, '0')
        val fileName = "$surahStr$verseStr.mp3"
        val localFile = File(cacheDir, "audio/$currentQari/$surahStr/$fileName")
        fun playIt() {
            startAudioPlayback(localFile, requestId,
                onCorrupt = { if (!hasRetried) playCurrentVerseAudio(requestId, true) }
            ) { handleVerseCompletion(requestId) }
        }
        if (localFile.exists() && localFile.length() > 0) { playIt(); return }
        downloadAudioFromServers("/$currentQari/$surahStr/$fileName", localFile,
            onSuccess = { if (requestId == playRequestId) playIt() },
            onFailure = { msg ->
                if (requestId == playRequestId && !isFinishing && !isDestroyed)
                    {
                    Toast.makeText(this, "Download error: $msg", Toast.LENGTH_SHORT).show()
                    mainHandler.postDelayed({ if (wantPlaying) playCurrentVerseAudio(requestId) }, 10_000)
                }
            })
    }

    /**
     * تلاش برای دانلود از همهٔ سرورهای موفق به‌ترتیب سرعت.
     * اگر اولی خطا داد، بعدی امتحان می‌شود.
     */
    private fun downloadAudioFromServers(relativePath: String, dest: File,
                                         onSuccess: () -> Unit, onFailure: (String) -> Unit) {
        Thread {
            val ok = AudioEngine.fetch(relativePath, dest)
            runOnUiThread { if (ok) onSuccess() else onFailure("retrying in 10 s") }
        }.start()
    }

    private fun startAudioPlayback(file: File, requestId: Int,
                                   onCorrupt: (() -> Unit)? = null,
                                   onComplete: (() -> Unit)? = null) {
        if (requestId != playRequestId || isFinishing || isDestroyed) return
        try { mediaPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
        try {
            val player = MediaPlayer()
            mediaPlayer = player
            player.setDataSource(file.absolutePath)
            player.prepare()
            applySpeed(player)
            player.setOnErrorListener { mp, _, _ ->
                try { mp.release() } catch (_: Exception) {}
                if (mediaPlayer === mp) mediaPlayer = null
                isPlayingAudio = false; btnPlayPause.text = "▶️"
                if (requestId == playRequestId) {
                    try { if (file.exists()) file.delete() } catch (_: Exception) {}
                    onCorrupt?.invoke()
                }
                true
            }
            player.setOnCompletionListener { mp ->
                try { mp.release() } catch (_: Exception) {}
                if (mediaPlayer === mp) mediaPlayer = null
                isPlayingAudio = false; btnPlayPause.text = "▶️"
                if (requestId == playRequestId) onComplete?.invoke()
            }
            player.start()
            isPlayingAudio = true; btnPlayPause.text = "⏸️"
            setControlsVisibility(false)
        } catch (_: Exception) {
            try { if (file.exists()) file.delete() } catch (_: Exception) {}
            try { mediaPlayer?.release() } catch (_: Exception) {}
            mediaPlayer = null; isPlayingAudio = false; btnPlayPause.text = "▶️"
            onCorrupt?.invoke()
        }
    }

    private fun handleVerseCompletion(requestId: Int) {
        if (requestId != playRequestId) return
        if (remainingRepeats > 0) { remainingRepeats--; playAudio() }
        else {
            isAutoAdvancing = true
            navigate(1)   // چون wantPlaying روشن است، خودش پخش را ادامه می‌دهد
            isAutoAdvancing = false
        }
    }

    private fun pauseAudio() {
        wantPlaying = false
        mediaPlayer?.apply {
            try { if (isPlaying) { pause(); isPlayingAudio = false; btnPlayPause.text = "▶️" } } catch (_: Exception) {}
        }
    }

    private fun stopAudio(showControls: Boolean = true) {
        playRequestId++
        mediaPlayer?.apply {
            try { if (isPlaying) stop() } catch (_: Exception) {}
            try { release() } catch (_: Exception) {}
        }
        mediaPlayer = null
        isPlayingAudio = false
        btnPlayPause.text = "▶️"
        if (showControls) setControlsVisibility(true)
    }

    // ==================================================================
    /** Keeps the current verse and the 9 after it on disk. */
    private fun prefetchNextVerses() {
        val qari = currentQari; val startS = surahId; val startV = verseNumber
        val dir = File(cacheDir, "audio/$qari"); val surahs = allSurahs
        AudioEngine.follow {
            val out = mutableListOf<Pair<String, File>>()
            var s = startS; var v = startV
            for (i in 0 until 10) {
                val count = surahs.find { it.chapterId == s }?.verses?.size ?: break
                if (v > count) { s++; v = 1; if (s > 114) s = 1 }
                if (v == 1 && s != 1 && s != 9) out.add("/$qari/bismillah.mp3" to File(dir, "bismillah.mp3"))
                val sur = s.toString().padStart(3, '0')
                val name = sur + v.toString().padStart(3, '0') + ".mp3"
                out.add("/$qari/$sur/$name" to File(dir, "$sur/$name"))
                v++
            }
            out
        }
    }

    private fun isNetworkAvailable(): Boolean = try {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val n = cm.activeNetwork ?: return false
        cm.getNetworkCapabilities(n)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    } catch (_: Exception) { false }

    // ==================================================================
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val focused = currentFocus
        if (focused != null && isChildOf(controlsLayout, focused)) return super.onKeyDown(keyCode, event)
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> { navigate(-1); true }
            KeyEvent.KEYCODE_DPAD_RIGHT -> { navigate(1); true }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { togglePlayPause(); true }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (controlsLayout.visibility == View.GONE) setControlsVisibility(true)
                controlsLayout.requestFocus(); btnPlayPause.requestFocus(); true
            }
            KeyEvent.KEYCODE_DPAD_UP -> { rootView.requestFocus(); true }
            else -> super.onKeyDown(keyCode, event)
        }
    }

    private fun isChildOf(parent: ViewGroup, child: View?): Boolean {
        if (child == null) return false
        var vp: ViewParent? = child.parent
        while (vp != null) { if (vp == parent) return true; vp = vp.parent }
        return false
    }

    override fun onPause() { super.onPause(); wantPlaying = false; stopAudio(showControls = false) }
    override fun onResume() { super.onResume(); prefetchNextVerses() }

    override fun onDestroy() {
        super.onDestroy()
        translationExecutor.shutdownNow()
        serverWaitExecutor.shutdownNow()
        mainHandler.removeCallbacksAndMessages(null)
        stopAudio(showControls = false)
        AudioEngine.stop()
        try { HistoryActivity.addRecord(this, surahId, surahName, verseNumber, totalVerses) } catch (_: Exception) {}
    }

    companion object {
        private const val REQ_LANG = 1001
    }
}
/**
 * نمایش هوشمند آیه و ترجمه: اندازهٔ قلم خودکار طوری انتخاب می‌شود که
 * بلندترین آیه هم کامل در صفحه جا شود.
 */
class SmartVerseView(context: Context) : View(context) {
    private val versePaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG)
    private val bismillahPaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG)
    private val translationPaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG)
    private val infoPaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG)

    private var info = ""
    private var bismillah = ""
    private var verse = ""
    private var translation = ""
    private var translationVisible = true

    private var infoLayout: StaticLayout? = null
    private var blocks = listOf<StaticLayout?>()
    private var blockHeight = 0f

    init { setLayerType(LAYER_TYPE_HARDWARE, null) }   // متن با هر فریمِ برف دوباره کشیده نمی‌شود

    fun setFonts(arabic: Typeface, other: Typeface) {
        if (versePaint.typeface === arabic && translationPaint.typeface === other) return
        versePaint.typeface = arabic
        bismillahPaint.typeface = arabic
        translationPaint.typeface = other
        fit()
    }

    private var style = 0
    private var colors: SmartColors.Scheme? = null

    fun setColors(c: SmartColors.Scheme) {
        colors = c
        val text = TextStyles.palette(style, c)
        versePaint.color = text[0]
        bismillahPaint.color = text[1]
        translationPaint.color = text[2]
        infoPaint.color = c.info
        invalidate()
    }

    fun setStyle(value: Int) {
        style = value
        colors?.let { setColors(it) }
    }

    fun setContent(info: String, bismillah: String, verse: String, translation: String, translationVisible: Boolean) {
        this.info = info
        this.bismillah = bismillah
        this.verse = verse
        this.translation = translation
        this.translationVisible = translationVisible
        fit()
    }

    fun setTranslation(text: String) {
        translation = text
        translationVisible = true
        fit()   // اندازه با ترجمهٔ واقعی دوباره حساب می‌شود
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = fit()

    private var controlsShown = true
    private fun maxHeight() = height * if (controlsShown) 0.76f else 0.88f

    fun reserveControls(shown: Boolean) {
        if (shown == controlsShown) return
        controlsShown = shown
        fit()
    }
    private fun textWidth() = (width * 0.93f).toInt().coerceAtLeast(1)

    @Suppress("DEPRECATION")
    private fun textBlock(text: String, paint: TextPaint, spacing: Float): StaticLayout? =
        if (text.isEmpty()) null
        else StaticLayout(text, paint, textWidth(), Layout.Alignment.ALIGN_CENTER, spacing, 0f, true)

    /** چیدمان با ضریب اندازهٔ داده‌شده؛ ارتفاع کل را برمی‌گرداند */
    private fun build(k: Float): Float {
        val h = height.toFloat()
        versePaint.textSize = h * 0.135f * k
        bismillahPaint.textSize = h * 0.135f * k * 0.68f
        // ترجمه در آیه‌های بلند دیرتر کوچک می‌شود و در آیه‌های کوتاه زیادی بزرگ نمی‌شود
        translationPaint.textSize = h * 0.064f * Math.min(1.15f, Math.pow(k.toDouble(), 0.75).toFloat())
        listOf(versePaint, bismillahPaint, translationPaint).forEach { softShadow(it) }
        blocks = listOf(
            textBlock(bismillah, bismillahPaint, 1.1f),
            textBlock(verse, versePaint, 1.2f),
            textBlock(translation, translationPaint, 1.15f)
        )
        val shown = blocks.filterNotNull()
        blockHeight = shown.sumOf { it.height }.toFloat() + h * 0.025f * Math.max(0, shown.size - 1)
        // هیچ کلمه‌ای نباید از وسط بشکند
        val broken = listOf(verse to versePaint, bismillah to bismillahPaint).any { (text, paint) ->
            text.split(' ').any { paint.measureText(it) > textWidth() }
        }
        return if (broken) Float.MAX_VALUE else blockHeight
    }

    /** سایهٔ نرم و سبک، متناسب با اندازهٔ قلم */
    private fun softShadow(p: TextPaint) =
        p.setShadowLayer(p.textSize * 0.16f, 0f, p.textSize * 0.06f, Color.argb(235, 0, 0, 0))

    private fun fit() {
        if (width == 0 || height == 0) return
        infoPaint.textSize = height * 0.038f
        softShadow(infoPaint)
        infoLayout = textBlock(info, infoPaint, 1f)
        // بزرگ‌ترین اندازه‌ای که آیه و ترجمه با هم در صفحه جا شوند
        var low = 0.05f
        var high = 3f
        repeat(11) {
            val mid = (low + high) / 2
            if (build(mid) <= maxHeight()) low = mid else high = mid
        }
        build(low)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val left = (width - textWidth()) / 2f
        infoLayout?.let {
            canvas.save()
            canvas.translate(left, height * 0.035f)
            it.draw(canvas)
            canvas.restore()
        }
        val area = maxHeight()
        // اگر حتی کوچک‌ترین اندازه هم جا نشد، کل متن کمی فشرده می‌شود
        val shrink = if (blockHeight > area) area / blockHeight else 1f
        canvas.save()
        canvas.translate(width / 2f, height * 0.095f + (area - blockHeight * shrink) / 2f)
        canvas.scale(shrink, shrink)
        canvas.translate(-textWidth() / 2f, 0f)
        blocks.forEachIndexed { i, block ->
            if (block == null) return@forEachIndexed
            if (i != 2 || translationVisible) TextStyles.draw(canvas, block, style)
            canvas.translate(0f, block.height + height * 0.025f)
        }
        canvas.restore()
    }
}
