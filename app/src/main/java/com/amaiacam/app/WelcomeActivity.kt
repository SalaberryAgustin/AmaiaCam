package com.amaiacam.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.amaiacam.app.databinding.ActivityWelcomeBinding

class WelcomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWelcomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        binding = ActivityWelcomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toggleTransport.isChecked = true
        binding.toggleAnimals.isChecked = true
        binding.toggleFood.isChecked = true
        binding.toggleMusic.isChecked = false
        binding.togglePiano.isChecked = false

        binding.togglePiano.setOnCheckedChangeListener { _, isChecked ->
            setStickerSectionEnabled(!isChecked)
            setMusicSectionEnabled(!isChecked)
            if (isChecked) binding.toggleMusic.isChecked = false
        }

        binding.btnStart.setOnClickListener {
            if (hasCameraPermission()) launchCamera()
            else requestCameraPermission()
        }
    }

    private fun setStickerSectionEnabled(enabled: Boolean) {
        val alpha = if (enabled) 1.0f else 0.38f
        binding.toggleTransport.isEnabled = enabled
        binding.toggleAnimals.isEnabled = enabled
        binding.toggleFood.isEnabled = enabled
        binding.cardStickers.alpha = alpha
        binding.tvStickerTitle.alpha = alpha
    }

    private fun setMusicSectionEnabled(enabled: Boolean) {
        val alpha = if (enabled) 1.0f else 0.38f
        binding.toggleMusic.isEnabled = enabled
        binding.cardMusic.alpha = alpha
        binding.tvMusicTitle.alpha = alpha
    }

    private fun launchCamera() {
        val piano = binding.togglePiano.isChecked
        val transport = binding.toggleTransport.isChecked
        val animals = binding.toggleAnimals.isChecked
        val food = binding.toggleFood.isChecked
        val anySticker = transport || animals || food

        val config = AppConfig(
            stickerTransport = if (!piano && anySticker) transport else true,
            stickerAnimals   = if (!piano && anySticker) animals else true,
            stickerFood      = if (!piano && anySticker) food else true,
            musicEnabled     = binding.toggleMusic.isChecked,
            pianoEnabled     = piano
        )

        startActivity(Intent(this, CameraActivity::class.java).apply {
            putExtra("config", config)
        })
    }

    private fun hasCameraPermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED

    private fun requestCameraPermission() {
        ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 100)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) launchCamera()
    }

    override fun onBackPressed() { /* bloqueado */ }
}
