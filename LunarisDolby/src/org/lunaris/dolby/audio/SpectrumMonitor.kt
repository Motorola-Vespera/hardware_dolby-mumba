/*
 * Copyright (C) 2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lunaris.dolby.audio

import android.media.audiofx.Visualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow

object SpectrumMonitor {
    const val BAND_COUNT = 24

    private val _bands = MutableStateFlow(FloatArray(BAND_COUNT))
    val bands: StateFlow<FloatArray> = _bands.asStateFlow()

    private val _hasSignal = MutableStateFlow(false)
    val hasSignal: StateFlow<Boolean> = _hasSignal.asStateFlow()

    private var visualizer: Visualizer? = null
    private var refCount = 0
    private val smoothed = FloatArray(BAND_COUNT)

    @Synchronized
    fun acquire() {
        refCount++
        if (refCount == 1) start()
    }

    @Synchronized
    fun release() {
        refCount = max(0, refCount - 1)
        if (refCount == 0) stop()
    }

    private fun start() {
        runCatching {
            val v = Visualizer(0)
            val range = Visualizer.getCaptureSizeRange()
            val size = range[1].coerceAtMost(512).coerceAtLeast(range[0])
            v.captureSize = size
            val rate = Visualizer.getMaxCaptureRate().coerceAtMost(20000)
            v.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(
                        visualizer: Visualizer?,
                        waveform: ByteArray?,
                        samplingRate: Int,
                    ) = Unit

                    override fun onFftDataCapture(
                        visualizer: Visualizer?,
                        fft: ByteArray?,
                        samplingRate: Int,
                    ) {
                        if (fft != null && fft.size >= 4) {
                            processFft(fft)
                        }
                    }
                },
                rate,
                false,
                true,
            )
            v.enabled = true
            visualizer = v
        }
    }

    private fun stop() {
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null
        smoothed.fill(0f)
        _bands.value = FloatArray(BAND_COUNT)
        _hasSignal.value = false
    }

    private fun processFft(fft: ByteArray) {
        val bins = fft.size / 2
        if (bins < 2) return
        var peak = 0f
        val next = FloatArray(BAND_COUNT)
        for (i in 0 until BAND_COUNT) {
            val t0 = i.toFloat() / BAND_COUNT
            val t1 = (i + 1).toFloat() / BAND_COUNT
            val b0 = (bins.toFloat().pow(t0)).toInt().coerceIn(1, bins - 1)
            val b1 = (bins.toFloat().pow(t1)).toInt().coerceIn(b0 + 1, bins)
            var sum = 0f
            for (b in b0 until b1) {
                val re = fft[b * 2].toFloat()
                val im = fft[b * 2 + 1].toFloat()
                sum += hypot(re, im)
            }
            val avg = sum / (b1 - b0)
            val norm = (ln(1f + avg) / 4.8f).coerceIn(0f, 1f)
            val prev = smoothed[i]
            val s = if (norm > prev) prev * 0.45f + norm * 0.55f else prev * 0.80f + norm * 0.20f
            smoothed[i] = s
            next[i] = s
            if (s > peak) peak = s
        }
        _hasSignal.value = peak > 0.03f
        _bands.value = next
    }
}
