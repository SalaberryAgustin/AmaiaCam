package com.amaiacam.app

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class AppConfig(
    val stickerTransport: Boolean = true,
    val stickerAnimals: Boolean = true,
    val stickerFood: Boolean = true,
    val musicEnabled: Boolean = false,
    val pianoEnabled: Boolean = false
) : Parcelable
