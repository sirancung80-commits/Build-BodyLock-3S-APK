package com.neo.bodylock3s

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsShowOptions

class MainActivity : AppCompatActivity() {

    private lateinit var overlayBadge: TextView
    private lateinit var accessBadge: TextView
    private lateinit var counterText: TextView
    private lateinit var adStatusText: TextView
    private lateinit var adCounterText: TextView
    private lateinit var btnWatchAd: Button
    private lateinit var previewOrb: FrameLayout
    private lateinit var previewOrbBg: GradientDrawable

    // Konfigurasi Produksi Terkunci (Unity Ads)
    private val unityGameId = "800497786"
    private val rewardedPlacementId = "BP_Rewarded_Android"
    private val isTestMode = false

    private var isAdLoaded = false

    private val auraColors = listOf(
        Pair("Cyan", "#00E5FF"),
        Pair("Emerald", "#00E676"),
        Pair("Gold", "#FFD740"),
        Pair("Crimson", "#FF1744")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#0B1120")

        val prefs = getSharedPreferences("quickshot_prefs", Context.MODE_PRIVATE)

        val scrollView = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0B1120"))
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 44, 40, 60)
        }

        // --- HEADER DENGAN LOGO APLIKASI ---
        val headerCard = createCard("#131C31", "#1E293B")
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val logoWrapper = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#0B1120"))
                setStroke(3, Color.parseColor("#00E5FF"))
            }
            val logoImg = ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.ic_launcher_foreground)
            }
            addView(logoImg, FrameLayout.LayoutParams(120, 120, Gravity.CENTER))
        }

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val appTitle = TextView(this).apply {
            text = "QuickShot 1-Tap"
            setTextColor(Color.WHITE)
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
        }

        val appSubtitle = TextView(this).apply {
            text = "Studio Tangkapan Layar Sekali Ketuk"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 12f
        }

        counterText = TextView(this).apply {
            setTextColor(Color.parseColor("#00E5FF"))
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 8, 0, 0)
        }

        titleCol.addView(appTitle)
        titleCol.addView(appSubtitle)
        titleCol.addView(counterText)

        headerRow.addView(logoWrapper, LinearLayout.LayoutParams(132, 132))
        headerRow.addView(titleCol)
        headerCard.addView(headerRow)
        root.addView(headerCard)

        // --- KARTU STATUS IZIN ---
        val statusCard = createCard("#131C31", "#1E293B")
        val statusHeader = TextView(this).apply {
            text = "STATUS SISTEM"
            setTextColor(Color.parseColor("#64748B"))
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
        }
        statusCard.addView(statusHeader)

        overlayBadge = TextView(this).apply {
            textSize = 13f
            setPadding(0, 14, 0, 6)
        }
        accessBadge = TextView(this).apply {
            textSize = 13f
            setPadding(0, 6, 0, 16)
        }
        statusCard.addView(overlayBadge)
        statusCard.addView(accessBadge)

        val permBtnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val btnOverlay = createStyledButton("1. Izin Overlay", "#1E293B", "#38BDF8").apply {
            layoutParams = LinearLayout.LayoutParams(0, 110, 1f).apply { marginEnd = 12 }
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                } else {
                    Toast.makeText(this@MainActivity, "Izin Overlay sudah aktif", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val btnAccess = createStyledButton("2. Aksesibilitas", "#1E293B", "#34D399").apply {
            layoutParams = LinearLayout.LayoutParams(0, 110, 1f).apply { marginStart = 12 }
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        permBtnRow.addView(btnOverlay)
        permBtnRow.addView(btnAccess)
        statusCard.addView(permBtnRow)
        root.addView(statusCard)

        // --- KARTU LIVE PREVIEW TOMBOL MELAYANG ---
        val previewCard = createCard("#131C31", "#1E293B")
        val previewLabel = TextView(this).apply {
            text = "PRATINJAU TOMBOL MELAYANG (LIVE)"
            setTextColor(Color.parseColor("#64748B"))
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
        }
        previewCard.addView(previewLabel)

        val previewStage = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                cornerRadius = 24f
                setColor(Color.parseColor("#0B1120"))
                setStroke(2, Color.parseColor("#1E293B"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                250
            ).apply { topMargin = 16 }
        }

        val savedSize = prefs.getInt("btn_size", 136)
        val savedAlpha = prefs.getInt("btn_alpha", 90)
        val savedColor = prefs.getString("btn_color", "#00E5FF") ?: "#00E5FF"

        previewOrbBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#E60F172A"))
            setStroke(5, Color.parseColor(savedColor))
        }

        previewOrb = FrameLayout(this).apply {
            background = previewOrbBg
            alpha = savedAlpha / 100f
            val icon = ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.ic_launcher_foreground)
            }
            addView(icon, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ).apply { setMargins(14, 14, 14, 14) })
        }

        previewStage.addView(previewOrb, FrameLayout.LayoutParams(savedSize, savedSize, Gravity.CENTER))
        previewCard.addView(previewStage)
        root.addView(previewCard)

        // --- KARTU KUSTOMISASI TAMPILAN & SUARA ---
        val customCard = createCard("#131C31", "#1E293B")

        val colorTitle = TextView(this).apply {
            text = "Warna Cincin Aura Tombol"
            setTextColor(Color.WHITE)
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
        }
        customCard.addView(colorTitle)

        val colorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 14, 0, 24)
        }

        for ((name, hex) in auraColors) {
            val chip = Button(this).apply {
                text = name
                textSize = 11f
                setTextColor(Color.WHITE)
                isAllCaps = false
                background = GradientDrawable().apply {
                    cornerRadius = 20f
                    setColor(Color.parseColor("#0B1120"))
                    setStroke(3, Color.parseColor(hex))
                }
                layoutParams = LinearLayout.LayoutParams(0, 92, 1f).apply {
                    setMargins(6, 0, 6, 0)
                }
                setOnClickListener {
                    prefs.edit().putString("btn_color", hex).apply()
                    previewOrbBg.setStroke(5, Color.parseColor(hex))
                    Toast.makeText(this@MainActivity, "Warna aura: $name", Toast.LENGTH_SHORT).show()
                }
            }
            colorRow.addView(chip)
        }
        customCard.addView(colorRow)

        val sizeLabel = TextView(this).apply {
            text = "Ukuran Tombol: $savedSize px"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 13f
        }
        val sizeSeek = SeekBar(this).apply {
            max = 200
            progress = savedSize
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    val safe = if (value < 90) 90 else value
                    sizeLabel.text = "Ukuran Tombol: $safe px"
                    prefs.edit().putInt("btn_size", safe).apply()
                    previewOrb.layoutParams = FrameLayout.LayoutParams(safe, safe, Gravity.CENTER)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        customCard.addView(sizeLabel)
        customCard.addView(sizeSeek)

        val alphaLabel = TextView(this).apply {
            text = "Kejelasan Tombol: $savedAlpha%"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 13f
            setPadding(0, 20, 0, 0)
        }
        val alphaSeek = SeekBar(this).apply {
            max = 100
            progress = savedAlpha
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    val safe = if (value < 30) 30 else value
                    alphaLabel.text = "Kejelasan Tombol: $safe%"
                    prefs.edit().putInt("btn_alpha", safe).apply()
                    previewOrb.alpha = safe / 100f
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        customCard.addView(alphaLabel)
        customCard.addView(alphaSeek)

        val soundSwitch = Switch(this).apply {
            text = "Suara Jepretan Kamera (Shutter)"
            setTextColor(Color.WHITE)
            textSize = 13f
            isChecked = prefs.getBoolean("shutter_sound", true)
            setPadding(0, 24, 0, 8)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("shutter_sound", checked).apply()
            }
        }
        customCard.addView(soundSwitch)
        root.addView(customCard)

        // --- KARTU DUKUNG DEVELOPER (IKLAN VIDEO REWARDED) ---
        val adsCard = createCard("#131C31", "#334155")
        val adsHeader = TextView(this).apply {
            text = "DUKUNG PENGEMBANG APLIKASI"
            setTextColor(Color.parseColor("#FFD740"))
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
        }
        adsCard.addView(adsHeader)

        adCounterText = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 12, 0, 4)
        }
        adsCard.addView(adCounterText)

        adStatusText = TextView(this).apply {
            text = "Menyiapkan tayangan video..."
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 12f
            setPadding(0, 0, 0, 16)
        }
        adsCard.addView(adStatusText)

        btnWatchAd = Button(this).apply {
            text = "🎬  TONTON IKLAN VIDEO"
            setTextColor(Color.parseColor("#0B1120"))
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                cornerRadius = 22f
                setColor(Color.parseColor("#FFD740"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                118
            )
            setOnClickListener {
                showRewardedAd()
            }
        }
        adsCard.addView(btnWatchAd)
        root.addView(adsCard)

        // --- TOMBOL UTAMA MULAI / MATIKAN OVERLAY ---
        val btnStart = Button(this).apply {
            text = "▶  MUNCULKAN TOMBOL MELAYANG"
            setTextColor(Color.parseColor("#0B1120"))
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                cornerRadius = 28f
                setColor(Color.parseColor("#00E5FF"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                130
            ).apply { topMargin = 8 }
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Aktifkan Izin Overlay terlebih dahulu!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (!isAccessibilityEnabled()) {
                    Toast.makeText(this@MainActivity, "Aktifkan layanan QuickShot 1-Tap di Aksesibilitas!", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                stopService(Intent(this@MainActivity, AimOverlayService::class.java))
                startService(Intent(this@MainActivity, AimOverlayService::class.java))
                Toast.makeText(this@MainActivity, "Tombol kamera aktif! Ketuk 1x untuk memotret layar.", Toast.LENGTH_SHORT).show()
            }
        }

        val btnStop = Button(this).apply {
            text = "■  SEMBUNYIKAN TOMBOL"
            setTextColor(Color.parseColor("#FF5252"))
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                cornerRadius = 28f
                setColor(Color.parseColor("#131C31"))
                setStroke(2, Color.parseColor("#FF5252"))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                115
            ).apply { topMargin = 18 }
            setOnClickListener {
                stopService(Intent(this@MainActivity, AimOverlayService::class.java))
                Toast.makeText(this@MainActivity, "Tombol melayang dimatikan", Toast.LENGTH_SHORT).show()
            }
        }

        root.addView(btnStart)
        root.addView(btnStop)

        scrollView.addView(root)
        setContentView(scrollView)

        initUnityAds()
    }

    private fun initUnityAds() {
        isAdLoaded = false
        adStatusText.text = "Menghubungkan layanan video..."
        adStatusText.setTextColor(Color.parseColor("#FFD740"))

        UnityAds.initialize(applicationContext, unityGameId, isTestMode, object : IUnityAdsInitializationListener {
            override fun onInitializationComplete() {
                runOnUiThread {
                    adStatusText.text = "Memuat video iklan..."
                    loadRewardedAd()
                }
            }

            override fun onInitializationFailed(error: UnityAds.UnityAdsInitializationError?, message: String?) {
                runOnUiThread {
                    adStatusText.text = "Koneksi video tertunda, coba beberapa saat lagi."
                    adStatusText.setTextColor(Color.parseColor("#94A3B8"))
                }
            }
        })
    }

    private fun loadRewardedAd() {
        UnityAds.load(rewardedPlacementId, object : IUnityAdsLoadListener {
            override fun onUnityAdsAdLoaded(id: String?) {
                runOnUiThread {
                    isAdLoaded = true
                    adStatusText.text = "● Video iklan siap diputar"
                    adStatusText.setTextColor(Color.parseColor("#00E676"))
                }
            }

            override fun onUnityAdsFailedToLoad(id: String?, error: UnityAds.UnityAdsLoadError?, message: String?) {
                runOnUiThread {
                    isAdLoaded = false
                    adStatusText.text = "Video belum tersedia saat ini, ketuk tombol di bawah untuk memuat ulang."
                    adStatusText.setTextColor(Color.parseColor("#94A3B8"))
                }
            }
        })
    }

    private fun showRewardedAd() {
        if (!isAdLoaded) {
            Toast.makeText(this, "Sedang memuat video iklan, silakan coba beberapa detik lagi...", Toast.LENGTH_SHORT).show()
            loadRewardedAd()
            return
        }

        UnityAds.show(this, rewardedPlacementId, UnityAdsShowOptions(), object : IUnityAdsShowListener {
            override fun onUnityAdsShowFailure(id: String?, error: UnityAds.UnityAdsShowError?, message: String?) {
                runOnUiThread {
                    isAdLoaded = false
                    adStatusText.text = "Gagal memutar video, memuat ulang..."
                    loadRewardedAd()
                }
            }

            override fun onUnityAdsShowStart(id: String?) {
                runOnUiThread {
                    isAdLoaded = false
                    adStatusText.text = "Memutar video..."
                }
            }

            override fun onUnityAdsShowClick(id: String?) {}

            override fun onUnityAdsShowComplete(id: String?, state: UnityAds.UnityAdsShowCompletionState?) {
                runOnUiThread {
                    if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                        val prefs = getSharedPreferences("quickshot_prefs", Context.MODE_PRIVATE)
                        val watched = prefs.getInt("ad_watch_count", 0) + 1
                        prefs.edit().putInt("ad_watch_count", watched).apply()
                        adCounterText.text = "Total Dukungan Video Ditonton: $watched kali"
                        Toast.makeText(this@MainActivity, "Terima kasih telah menonton sampai selesai!", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this@MainActivity, "Video ditutup sebelum selesai.", Toast.LENGTH_SHORT).show()
                    }
                    loadRewardedAd()
                }
            }
        })
    }

    override fun onResume() {
        super.onResume()
        val prefs = getSharedPreferences("quickshot_prefs", Context.MODE_PRIVATE)
        val count = prefs.getInt("shot_count", 0)
        val watched = prefs.getInt("ad_watch_count", 0)

        counterText.text = "Total Jepretan Tersimpan: $count gambar"
        adCounterText.text = "Total Dukungan Video Ditonton: $watched kali"

        val overlayOk = Settings.canDrawOverlays(this)
        val accessOk = isAccessibilityEnabled()

        overlayBadge.text = if (overlayOk) "● Izin Tampil di Atas Aplikasi: AKTIF" else "● Izin Tampil di Atas Aplikasi: BELUM AKTIF"
        overlayBadge.setTextColor(if (overlayOk) Color.parseColor("#00E676") else Color.parseColor("#FF5252"))

        accessBadge.text = if (accessOk) "● Layanan Aksesibilitas QuickShot: AKTIF" else "● Layanan Aksesibilitas QuickShot: BELUM AKTIF"
        accessBadge.setTextColor(if (accessOk) Color.parseColor("#00E676") else Color.parseColor("#FF5252"))
    }

    private fun createCard(bgHex: String, strokeHex: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 28, 32, 28)
            background = GradientDrawable().apply {
                cornerRadius = 32f
                setColor(Color.parseColor(bgHex))
                setStroke(2, Color.parseColor(strokeHex))
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 24 }
        }
    }

    private fun createStyledButton(label: String, bgHex: String, textHex: String): Button {
        return Button(this).apply {
            text = label
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.parseColor(textHex))
            setTypeface(null, Typeface.BOLD)
            background = GradientDrawable().apply {
                cornerRadius = 22f
                setColor(Color.parseColor(bgHex))
                setStroke(2, Color.parseColor(textHex))
            }
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().contains(packageName)) {
                return true
            }
        }
        return false
    }
}
