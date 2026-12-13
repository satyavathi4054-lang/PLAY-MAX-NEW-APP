package com.playmax.app

import android.content.Context
import android.media.AudioManager
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import androidx.media3.ui.TrackSelectionDialogBuilder

@androidx.annotation.OptIn(UnstableApi::class)
class PlayerActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_URL = "url"
        const val EXTRA_TITLE = "title"
        private const val KEY_POS = "pos"
    }
    private lateinit var playerView: PlayerView
    private lateinit var hud: TextView
    private lateinit var btnUnlock: View
    private lateinit var audio: AudioManager
    private var player: ExoPlayer? = null
    private val speeds = floatArrayOf(1f, 1.25f, 1.5f, 2f, 0.5f)
    private var speedIdx = 0
    private var locked = false
    private var brightness = -1f
    private var volumeAcc = 0f
    private val hideHud = Runnable { hud.visibility = View.GONE }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()
        audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        playerView = findViewById(R.id.playerView)
        hud = findViewById(R.id.hud)
        btnUnlock = findViewById(R.id.btnUnlock)
        val url = intent.getStringExtra(EXTRA_URL) ?: run { finish(); return }
        val title = intent.getStringExtra(EXTRA_TITLE) ?: ""
        setupPlayer(url, savedInstanceState?.getLong(KEY_POS) ?: 0L)
        wireControls(title)
        wireGestures()
    }
    private fun setupPlayer(url: String, startPos: Long) {
        val trackSelector = DefaultTrackSelector(this).apply {
            setParameters(buildUponParameters().setConstrainAudioChannelCountToDeviceCapabilities(false))
        }
        val renderers = DefaultRenderersFactory(this)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
        val http = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setUserAgent("PlayMax/1.0")
            .setConnectTimeoutMs(15_000).setReadTimeoutMs(15_000)
        val exo = ExoPlayer.Builder(this, renderers)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(DefaultMediaSourceFactory(http))
            .setSeekBackIncrementMs(10_000).setSeekForwardIncrementMs(10_000).build()
        exo.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Toast.makeText(this@PlayerActivity, "Playback error: ${error.errorCodeName}", Toast.LENGTH_LONG).show()
            }
        })
        playerView.player = exo
        exo.setMediaItem(MediaItem.fromUri(url), startPos)
        exo.prepare()
        exo.playWhenReady = true
        player = exo
    }
    private fun wireControls(title: String) {
        playerView.findViewById<TextView>(R.id.tvTitle).text = title
        playerView.findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        playerView.findViewById<View>(R.id.btnAudioSubs).setOnClickListener {
            AlertDialog.Builder(this).setItems(arrayOf("Audio", "Subtitles")) { _, i ->
                trackDialog(if (i == 0) C.TRACK_TYPE_AUDIO else C.TRACK_TYPE_TEXT)
            }.show()
        }
        val speed = playerView.findViewById<TextView>(R.id.btnSpeed)
        speed.setOnClickListener {
            speedIdx = (speedIdx + 1) % speeds.size
            player?.setPlaybackSpeed(speeds[speedIdx])
            speed.text = "Speed ${speeds[speedIdx]}x"
        }
        playerView.findViewById<View>(R.id.btnLock).setOnClickListener { setLocked(true) }
        btnUnlock.setOnClickListener { setLocked(false) }
    }
    private fun trackDialog(type: Int) {
        val p = player ?: return
        TrackSelectionDialogBuilder(this, if (type == C.TRACK_TYPE_AUDIO) "Audio" else "Subtitles", p, type)
            .setAllowAdaptiveSelections(false).build().show()
    }
    private fun setLocked(on: Boolean) {
        locked = on
        playerView.useController = !on
        if (on) playerView.hideController()
        btnUnlock.visibility = if (on) View.VISIBLE else View.GONE
    }
    private fun wireGestures() {
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                if (locked) return true
                if (playerView.isControllerFullyVisible) playerView.hideController() else playerView.showController()
                return true
            }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (locked) return true
                val p = player ?: return true
                if (e.x < playerView.width / 2f) { p.seekBack(); showHud("−10 s") }
                else { p.seekForward(); showHud("+10 s") }
                return true
            }
            override fun onScroll(e1: MotionEvent?, e2: MotionEvent, distanceX: Float, distanceY: Float): Boolean {
                if (locked || e1 == null) return false
                val frac = distanceY / playerView.height
                if (e1.x < playerView.width / 2f) changeBrightness(frac) else changeVolume(frac)
                return true
            }
        })
        playerView.setOnTouchListener { _, ev -> detector.onTouchEvent(ev) }
    }
    private fun changeBrightness(frac: Float) {
        val lp = window.attributes
        if (brightness < 0f) brightness = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
        brightness = (brightness + frac).coerceIn(0.02f, 1f)
        lp.screenBrightness = brightness
        window.attributes = lp
        showHud("Brightness ${(brightness * 100).toInt()}%")
    }
    private fun changeVolume(frac: Float) {
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        volumeAcc += frac * max * 1.5f
        val step = volumeAcc.toInt()
        if (step != 0) {
            val now = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, (now + step).coerceIn(0, max), 0)
            volumeAcc -= step
        }
        showHud("Volume ${audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / max}%")
    }
    private fun showHud(message: String) {
        hud.text = message
        hud.visibility = View.VISIBLE
        hud.removeCallbacks(hideHud)
        hud.postDelayed(hideHud, 900)
    }
    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong(KEY_POS, player?.currentPosition ?: 0L)
        super.onSaveInstanceState(outState)
    }
    override fun onStop() { super.onStop(); player?.pause() }
    override fun onDestroy() { playerView.player = null; player?.release(); player = null; super.onDestroy() }
}