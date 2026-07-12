package com.oneandonly.dsagym.audio

import android.media.AudioManager
import android.media.ToneGenerator

/**
 * Uses ToneGenerator for lightweight synthesized feedback tones,
 * avoiding the need for bundled sound assets while staying fully offline.
 */
class SoundPlayer {

    private val toneGenerator: ToneGenerator by lazy {
        ToneGenerator(AudioManager.STREAM_MUSIC, 80)
    }

    fun playCorrect(muted: Boolean) {
        if (muted) return
        runCatching { toneGenerator.startTone(ToneGenerator.TONE_PROP_ACK, 120) }
    }

    fun playWrong(muted: Boolean) {
        if (muted) return
        runCatching { toneGenerator.startTone(ToneGenerator.TONE_PROP_NACK, 180) }
    }

    fun playTap(muted: Boolean) {
        if (muted) return
        runCatching { toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 60) }
    }
}
