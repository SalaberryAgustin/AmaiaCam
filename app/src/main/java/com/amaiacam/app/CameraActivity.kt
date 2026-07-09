package com.amaiacam.app

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.amaiacam.app.databinding.ActivityCameraBinding
import kotlin.math.abs

class CameraActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCameraBinding
    private lateinit var config: AppConfig
    private val handler = Handler(Looper.getMainLooper())

    private val pianoPlayer = PianoPlayer()
    private val musicPlayer = MusicPlayer()

    // Exit gesture
    private var topFingerDown = false
    private var bottomFingerDown = false
    private var exitRunnable: Runnable? = null

    // Confetti rapid-tap detection
    private var tapCount = 0
    private var firstTapTime = 0L
    private val CONFETTI_WINDOW_MS = 1500L
    private val CONFETTI_TAP_THRESHOLD = 6
    private var confettiShown = false

    // Single-note guard for multi-finger piano
    private var pianoFiredThisEvent = false

    private val stickersTransport = listOf("🚀","🚂","✈️","🚁","🚗","🚕","🚒","🚑","🛸","🚢","🏎️","🚜","🛵","🚲","🛶")
    private val stickersAnimals   = listOf("🐶","🐱","🐭","🐹","🐰","🦊","🐻","🐼","🐨","🐯","🦁","🐸","🐧","🦋","🐬")
    private val stickersFood      = listOf("🍦","🍧","🍨","🍩","🍪","🎂","🍭","🍬","🧁","🍓","🍉","🍕","🧇","🌮","🍔")
    private val confettiEmojis    = listOf("🎉","🎊","⭐","🌟","💫","✨","🎈","🎀","🌈","🏆")

    private val activeStickers = mutableListOf<String>()

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemUI()

        config = intent.getParcelableExtra("config") ?: AppConfig()

        binding = ActivityCameraBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (config.stickerTransport) activeStickers.addAll(stickersTransport)
        if (config.stickerAnimals)   activeStickers.addAll(stickersAnimals)
        if (config.stickerFood)      activeStickers.addAll(stickersFood)
        if (activeStickers.isEmpty()) activeStickers.addAll(stickersAnimals)

        startCamera()

        if (config.musicEnabled) musicPlayer.start()
        if (config.pianoEnabled) {
            pianoPlayer.init()
            binding.songLabel.visibility = View.VISIBLE
            binding.songLabel.text = pianoPlayer.getCurrentSongName()
        }

        // Screen pinning — lock app, hide notifications & nav
        startLockTask()

        binding.cameraOverlay.setOnTouchListener { _, event ->
            handleTouch(event)
            true
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun handleTouch(event: MotionEvent) {
        val screenHeight = binding.root.height.toFloat()
        val topZone    = screenHeight * 0.10f
        val bottomZone = screenHeight * 0.90f

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pianoFiredThisEvent = false
                checkExitZones(event, topZone, bottomZone)
                if (!topFingerDown && !bottomFingerDown) {
                    registerTap(event.x, event.y)
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                checkExitZones(event, topZone, bottomZone)
                // Multi-finger: only fire piano/sticker once per gesture
                if (!topFingerDown && !bottomFingerDown && !pianoFiredThisEvent) {
                    pianoFiredThisEvent = true
                    registerTap(event.x, event.y)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                topFingerDown    = false
                bottomFingerDown = false
                pianoFiredThisEvent = false
                cancelExitCountdown()
            }
        }
    }

    private fun checkExitZones(event: MotionEvent, topZone: Float, bottomZone: Float) {
        for (i in 0 until event.pointerCount) {
            val y = event.getY(i)
            if (y < topZone)    topFingerDown    = true
            if (y > bottomZone) bottomFingerDown = true
        }
        if (topFingerDown && bottomFingerDown) startExitCountdown()
    }

    private fun registerTap(x: Float, y: Float) {
        val now = System.currentTimeMillis()
        if (tapCount == 0) {
            firstTapTime = now
            confettiShown = false
        }
        if (now - firstTapTime <= CONFETTI_WINDOW_MS) {
            tapCount++
        } else {
            tapCount = 1
            firstTapTime = now
            confettiShown = false
        }

        if (config.pianoEnabled) {
            val noteEmoji = pianoPlayer.nextNote()
            showSticker(x, y, noteEmoji)
            binding.songLabel.text = pianoPlayer.getCurrentSongName()
        } else {
            showSticker(x, y, activeStickers.random())
        }

        if (tapCount >= CONFETTI_TAP_THRESHOLD && !confettiShown) {
            confettiShown = true
            tapCount = 0
            triggerConfetti()
        }
    }

    private fun triggerConfetti() {
        // Vibrate
        vibrate()

        // Shake the camera view
        val shakeAnim = android.view.animation.TranslateAnimation(
            -18f, 18f, -8f, 8f
        ).apply {
            duration = 60
            repeatCount = 6
            repeatMode = android.view.animation.Animation.REVERSE
            interpolator = android.view.animation.AccelerateDecelerateInterpolator()
        }
        binding.previewView.startAnimation(shakeAnim)

        // Burst confetti emojis all over the screen
        val screenW = binding.root.width.toFloat()
        val screenH = binding.root.height.toFloat()
        val count = 22
        for (i in 0 until count) {
            val delay = (i * 60L)
            val x = (30..( screenW.toInt() - 30)).random().toFloat()
            val y = (30..(screenH.toInt() - 30)).random().toFloat()
            val emoji = confettiEmojis.random()
            handler.postDelayed({ showConfettiPiece(x, y, emoji) }, delay)
        }
    }

    private fun showConfettiPiece(x: Float, y: Float, emoji: String) {
        val tv = TextView(this).apply {
            text = emoji
            textSize = (36..72).random().toFloat()
            alpha = 0f
            scaleX = 0.1f
            scaleY = 0.1f
        }
        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            leftMargin = x.toInt()
            topMargin  = y.toInt()
        }
        binding.stickerContainer.addView(tv, params)

        tv.animate()
            .alpha(1f).scaleX(1.4f).scaleY(1.4f)
            .setDuration(200)
            .setInterpolator(android.view.animation.OvershootInterpolator(3f))
            .withEndAction {
                tv.animate()
                    .translationY(-120f).alpha(0f).scaleX(0.5f).scaleY(0.5f)
                    .setDuration(600)
                    .setInterpolator(android.view.animation.AccelerateInterpolator())
                    .withEndAction { binding.stickerContainer.removeView(tv) }
                    .start()
            }.start()
    }

    private fun vibrate() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                val effect = VibrationEffect.createWaveform(longArrayOf(0, 80, 60, 80, 60, 120), -1)
                vm.defaultVibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                @Suppress("DEPRECATION")
                v.vibrate(longArrayOf(0, 80, 60, 80, 60, 120), -1)
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun showSticker(x: Float, y: Float, emoji: String) {
        val tv = TextView(this).apply {
            text = emoji
            textSize = (60..90).random().toFloat()
            setPadding(4, 4, 4, 4)
            alpha = 0f
            scaleX = 0.1f
            scaleY = 0.1f
        }
        val offsetX = (-60..60).random().toFloat()
        val offsetY = (-60..60).random().toFloat()
        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            leftMargin = (x + offsetX - 50).toInt().coerceAtLeast(0)
            topMargin  = (y + offsetY - 50).toInt().coerceAtLeast(0)
        }
        binding.stickerContainer.addView(tv, params)

        tv.animate()
            .alpha(1f).scaleX(1.6f).scaleY(1.6f)
            .setDuration(280)
            .setInterpolator(android.view.animation.OvershootInterpolator(2.5f))
            .withEndAction {
                tv.animate().scaleX(1.0f).scaleY(1.0f).setDuration(180)
                    .setInterpolator(android.view.animation.DecelerateInterpolator())
                    .withEndAction {
                        tv.animate().scaleX(1.08f).scaleY(1.08f).setDuration(400)
                            .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
                            .withEndAction {
                                tv.animate().scaleX(1.0f).scaleY(1.0f).setDuration(400)
                                    .setInterpolator(android.view.animation.AccelerateDecelerateInterpolator())
                                    .withEndAction {
                                        tv.animate().scaleX(1.9f).scaleY(1.9f).alpha(0f)
                                            .setDuration(260)
                                            .setInterpolator(android.view.animation.AccelerateInterpolator(2f))
                                            .withEndAction { binding.stickerContainer.removeView(tv) }
                                            .start()
                                    }.start()
                            }.start()
                    }.start()
            }.start()
    }

    private fun startExitCountdown() {
        if (exitRunnable != null) return
        binding.exitHint.visibility = View.VISIBLE
        exitRunnable = Runnable {
            stopLockTask()
            musicPlayer.stop()
            pianoPlayer.release()
            finish()
        }
        handler.postDelayed(exitRunnable!!, 3000)
    }

    private fun cancelExitCountdown() {
        exitRunnable?.let { handler.removeCallbacks(it) }
        exitRunnable = null
        binding.exitHint.visibility = View.GONE
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }
            try {
                provider.unbindAll()
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, preview)
            } catch (e: Exception) { e.printStackTrace() }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun hideSystemUI() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        )
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUI()
    }

    override fun onDestroy() {
        super.onDestroy()
        musicPlayer.stop()
        pianoPlayer.release()
    }

    override fun onBackPressed() { /* bloqueado */ }
}
