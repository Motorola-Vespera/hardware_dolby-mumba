/*
 * Copyright (C) 2026 Lunaris AOSP
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lunaris.dolby.audio

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioManager
import android.media.Spatializer
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.LoudnessEnhancer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

data class StudioState(
    val enabled: Boolean = false,
    val preampDb: Float = 0f,
    val balance: Int = 0,
    val bassEnabled: Boolean = false,
    val bassDb: Float = 6f,
    val bassFreq: Int = 120,
    val clarityEnabled: Boolean = false,
    val clarityDb: Float = 4f,
    val warmthEnabled: Boolean = false,
    val warmthDb: Float = 4f,
    val warmthSilkDb: Float = 2f,
    val compressorEnabled: Boolean = false,
    val compMultiband: Boolean = true,
    val compThresholdDb: Float = -18f,
    val compRatio: Float = 3f,
    val limiterEnabled: Boolean = true,
    val limiterThresholdDb: Float = -1f,
    val loudnessEnabled: Boolean = false,
    val loudnessDb: Float = 6f,
    val available: Boolean = true,
    val spatialActive: Boolean = false,
)

object StudioEngine {

    private const val TAG = "Dolby-Studio"
    private const val PREFS = "studio_prefs"
    private const val PRIORITY = 100
    private const val CHANNELS = 2
    private const val MAX_BALANCE_ATTENUATION_DB = 24f

    private val _state = MutableStateFlow(StudioState())
    val state: StateFlow<StudioState> = _state.asStateFlow()

    private var prefs: SharedPreferences? = null
    private var dynamics: DynamicsProcessing? = null
    private var loudness: LoudnessEnhancer? = null

    @Synchronized
    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        _state.value = load(p)
        val spat = runCatching { context.getSystemService(AudioManager::class.java)?.spatializer }.getOrNull()
        spat?.addOnSpatializerStateChangedListener(
            context.mainExecutor,
            object : Spatializer.OnSpatializerStateChangedListener {
                override fun onSpatializerEnabledChanged(s: Spatializer, enabled: Boolean) =
                    setSpatialActive(enabled)

                override fun onSpatializerAvailableChanged(s: Spatializer, available: Boolean) {}
            },
        )
        if (spat?.isEnabled == true) setSpatialActive(true) else apply()
    }

    fun setSpatialActive(active: Boolean) {
        if (prefs == null || _state.value.spatialActive == active) return
        update { it.copy(spatialActive = active) }
    }

    fun update(transform: (StudioState) -> StudioState) {
        val next = transform(_state.value).let { if (it.spatialActive) it.copy(enabled = false) else it }
        _state.value = next
        prefs?.let { save(it, next) }
        apply()
    }

    fun reset() = update { StudioState(available = it.available, spatialActive = it.spatialActive) }

    @Synchronized
    private fun apply() {
        val s = _state.value
        if (s.spatialActive) {
            release()
            return
        }
        try {
            val dp = dynamics ?: createDynamics().also { dynamics = it }
            applyDynamics(dp, s)
            val le = loudness ?: LoudnessEnhancer(0).also { loudness = it }
            le.setTargetGain((s.loudnessDb * 100).toInt())
            le.enabled = s.enabled && s.loudnessEnabled
            if (!s.available) _state.value = s.copy(available = true)
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to apply studio effects", e)
            release()
            if (s.available) _state.value = s.copy(available = false)
        }
    }

    private fun createDynamics(): DynamicsProcessing {
        val s = _state.value
        val builder = DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            CHANNELS,
            true, 2,
            true, 3,
            true, 4,
            true,
        ).setPreferredFrameDuration(10f)
        val pre = DynamicsProcessing.Eq(true, true, 2).apply {
            setBand(0, DynamicsProcessing.EqBand(true, s.bassFreq.toFloat(), 0f))
            setBand(1, DynamicsProcessing.EqBand(true, 20000f, 0f))
        }
        val mbc = DynamicsProcessing.Mbc(true, true, 3).apply {
            setBand(0, mbcBand(s, 0))
            setBand(1, mbcBand(s, 1))
            setBand(2, mbcBand(s, 2))
        }
        val post = DynamicsProcessing.Eq(true, true, 4).apply {
            setBand(0, DynamicsProcessing.EqBand(true, 250f, 0f))
            setBand(1, DynamicsProcessing.EqBand(true, 2500f, 0f))
            setBand(2, DynamicsProcessing.EqBand(true, 7000f, 0f))
            setBand(3, DynamicsProcessing.EqBand(true, 20000f, 0f))
        }
        builder.setPreEqAllChannelsTo(pre)
        builder.setMbcAllChannelsTo(mbc)
        builder.setPostEqAllChannelsTo(post)
        builder.setLimiterAllChannelsTo(limiter(s))
        return DynamicsProcessing(PRIORITY, 0, builder.build())
    }

    private fun mbcBand(s: StudioState, band: Int): DynamicsProcessing.MbcBand {
        val cutoff = when (band) {
            0 -> 250f
            1 -> 2500f
            else -> 20000f
        }
        val ratio = if (s.compressorEnabled) s.compRatio else 1f
        val threshold = if (s.compressorEnabled) s.compThresholdDb else 0f
        val makeup = (-threshold) * (1f - 1f / ratio) * 0.5f
        val attack = if (s.compMultiband) {
            when (band) {
                0 -> 15f
                1 -> 5f
                else -> 2f
            }
        } else {
            3f
        }
        val release = if (s.compMultiband) {
            when (band) {
                0 -> 120f
                1 -> 70f
                else -> 45f
            }
        } else {
            80f
        }
        return DynamicsProcessing.MbcBand(
            true, cutoff,
            attack, release,
            ratio, threshold,
            1f, -90f, 1f,
            0f, makeup,
        )
    }

    private fun limiter(s: StudioState) = DynamicsProcessing.Limiter(
        true, s.limiterEnabled, 0,
        1f, 60f, 10f,
        s.limiterThresholdDb, 0f,
    )

    private inline fun step(name: String, block: () -> Unit) {
        try {
            block()
        } catch (e: Throwable) {
            Log.w(TAG, "Stage $name failed: ${e.message}")
        }
    }

    private fun applyDynamics(dp: DynamicsProcessing, s: StudioState) {
        val attenuation = abs(s.balance) / 100f * MAX_BALANCE_ATTENUATION_DB
        val left = s.preampDb - if (s.balance > 0) attenuation else 0f
        val right = s.preampDb - if (s.balance < 0) attenuation else 0f
        step("input") {
            dp.setInputGainbyChannel(0, left)
            dp.setInputGainbyChannel(1, right)
        }
        step("bass") {
            dp.setPreEqBandAllChannelsTo(
                0,
                DynamicsProcessing.EqBand(true, s.bassFreq.toFloat(), if (s.bassEnabled) s.bassDb else 0f),
            )
        }
        step("mbc") {
            for (b in 0..2) dp.setMbcBandAllChannelsTo(b, mbcBand(s, b))
        }
        step("post_eq") {
            dp.setPostEqBandAllChannelsTo(
                0, DynamicsProcessing.EqBand(true, 250f, if (s.warmthEnabled) s.warmthDb else 0f),
            )
            dp.setPostEqBandAllChannelsTo(
                2, DynamicsProcessing.EqBand(true, 7000f, if (s.clarityEnabled) s.clarityDb else 0f),
            )
            dp.setPostEqBandAllChannelsTo(
                3, DynamicsProcessing.EqBand(true, 20000f, if (s.warmthEnabled) -s.warmthSilkDb else 0f),
            )
        }
        step("limiter") { dp.setLimiterAllChannelsTo(limiter(s)) }

        val active = s.preampDb != 0f || s.balance != 0 || s.bassEnabled || s.clarityEnabled ||
            s.warmthEnabled || s.compressorEnabled || s.limiterEnabled
        dp.enabled = s.enabled && active
    }

    @Synchronized
    fun release() {
        runCatching { dynamics?.release() }
        runCatching { loudness?.release() }
        dynamics = null
        loudness = null
    }

    private fun load(p: SharedPreferences) = StudioState(
        enabled = p.getBoolean("enabled", false),
        preampDb = p.getFloat("preamp_db", 0f),
        balance = p.getInt("balance", 0),
        bassEnabled = p.getBoolean("bass_enabled", false),
        bassDb = p.getFloat("bass_db", 6f),
        bassFreq = p.getInt("bass_freq", 120),
        clarityEnabled = p.getBoolean("clarity_enabled", false),
        clarityDb = p.getFloat("clarity_db", 4f),
        warmthEnabled = p.getBoolean("warmth_enabled", false),
        warmthDb = p.getFloat("warmth_db", 4f),
        warmthSilkDb = p.getFloat("warmth_silk_db", 2f),
        compressorEnabled = p.getBoolean("comp_enabled", false),
        compMultiband = p.getBoolean("comp_multiband", true),
        compThresholdDb = p.getFloat("comp_threshold", -18f),
        compRatio = p.getFloat("comp_ratio", 3f),
        limiterEnabled = p.getBoolean("limiter_enabled", true),
        limiterThresholdDb = p.getFloat("limiter_threshold", -1f),
        loudnessEnabled = p.getBoolean("loudness_enabled", false),
        loudnessDb = p.getFloat("loudness_db", 6f),
    )

    private fun save(p: SharedPreferences, s: StudioState) {
        p.edit()
            .putBoolean("enabled", s.enabled)
            .putFloat("preamp_db", s.preampDb)
            .putInt("balance", s.balance)
            .putBoolean("bass_enabled", s.bassEnabled)
            .putFloat("bass_db", s.bassDb)
            .putInt("bass_freq", s.bassFreq)
            .putBoolean("clarity_enabled", s.clarityEnabled)
            .putFloat("clarity_db", s.clarityDb)
            .putBoolean("warmth_enabled", s.warmthEnabled)
            .putFloat("warmth_db", s.warmthDb)
            .putFloat("warmth_silk_db", s.warmthSilkDb)
            .putBoolean("comp_enabled", s.compressorEnabled)
            .putBoolean("comp_multiband", s.compMultiband)
            .putFloat("comp_threshold", s.compThresholdDb)
            .putFloat("comp_ratio", s.compRatio)
            .putBoolean("limiter_enabled", s.limiterEnabled)
            .putFloat("limiter_threshold", s.limiterThresholdDb)
            .putBoolean("loudness_enabled", s.loudnessEnabled)
            .putFloat("loudness_db", s.loudnessDb)
            .apply()
    }
}
