package com.example.audio

import com.example.data.QariAcousticContour
import com.example.data.WordTimingSpan
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sqrt

enum class PaceVerdict {
    BALANCED,
    FASTER_THAN_QARI,
    SLOWER_THAN_QARI
}

/**
 * Compact normalized acoustic profile computed offline from a user's 16 kHz PCM WAV recording.
 * Every bin in [energyBins] is 0f..1f; every bin in [pitchBins] is 0f..1f (0f = unvoiced/silence,
 * otherwise relative semitones -12..+12 mapped to 0.04f..1f around the speaker's median pitch).
 */
data class VoiceContourAnalysis(
    val durationMs: Long,
    val activeSpeechMs: Long,
    val energyBins: List<Float>,
    val pitchBins: List<Float>,
    val paceRatio: Float?,
    val verdict: PaceVerdict?
)

/**
 * Pure-Kotlin offline DSP analyzer for the Visual Tajweed Mirror.
 * Computes RMS energy envelope, autocorrelation F0 pitch contour, active speech duration,
 * and pace comparison against either a Qari's Colab acoustic contour or bundled word timings.
 */
object AcousticMirrorAnalyzer {

    const val DEFAULT_BINS = 32
    private const val MIN_HZ = 75f
    private const val MAX_HZ = 420f

    fun analyzeWavFile(
        wavFile: File,
        qariWordTimings: List<WordTimingSpan>? = null,
        qariContour: QariAcousticContour? = null,
        bins: Int = DEFAULT_BINS
    ): VoiceContourAnalysis? {
        if (!wavFile.exists() || wavFile.length() <= 44L) return null
        val bytes = runCatching { wavFile.readBytes() }.getOrNull() ?: return null
        return analyzeWavBytes(bytes, qariWordTimings, qariContour, bins)
    }

    fun analyzeWavBytes(
        wavBytes: ByteArray,
        qariWordTimings: List<WordTimingSpan>? = null,
        qariContour: QariAcousticContour? = null,
        bins: Int = DEFAULT_BINS
    ): VoiceContourAnalysis? {
        if (wavBytes.size <= 44) return null
        val header = ByteBuffer.wrap(wavBytes, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
        val sampleRate = header.getInt(24).takeIf { it in 8_000..48_000 } ?: 16_000
        val dataSize = wavBytes.size - 44
        val sampleCount = dataSize / 2
        if (sampleCount < sampleRate / 10) return null

        val samples = FloatArray(sampleCount)
        val pcmBuf = ByteBuffer.wrap(wavBytes, 44, sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until sampleCount) {
            samples[i] = pcmBuf.short / 32768f
        }
        return analyzePcmSamples(samples, sampleRate, qariWordTimings, qariContour, bins)
    }

    fun analyzePcmSamples(
        samples: FloatArray,
        sampleRate: Int,
        qariWordTimings: List<WordTimingSpan>? = null,
        qariContour: QariAcousticContour? = null,
        bins: Int = DEFAULT_BINS
    ): VoiceContourAnalysis? {
        if (samples.isEmpty() || sampleRate <= 0 || bins <= 0) return null
        val durationMs = (samples.size * 1000L) / sampleRate
        val frameSize = (sampleRate * 0.04f).toInt().coerceAtLeast(160) // 40 ms
        val hop = (frameSize / 2).coerceAtLeast(80) // 20 ms
        val frameCount = ((samples.size - frameSize) / hop + 1).coerceAtLeast(1)

        val rms = FloatArray(frameCount)
        var peakRms = 0f
        for (f in 0 until frameCount) {
            val start = f * hop
            val end = (start + frameSize).coerceAtMost(samples.size)
            var sumSq = 0.0
            for (k in start until end) {
                val s = samples[k]
                sumSq += (s * s)
            }
            val value = sqrt(sumSq / (end - start).coerceAtLeast(1)).toFloat()
            rms[f] = value
            if (value > peakRms) peakRms = value
        }

        val silenceThreshold = (peakRms * 0.14f).coerceAtLeast(0.015f)
        val activeFrames = rms.count { it >= silenceThreshold }
        val activeSpeechMs = (activeFrames * hop * 1000L) / sampleRate

        val normRms = FloatArray(frameCount) { idx ->
            if (peakRms > 1e-6f) (rms[idx] / peakRms).coerceIn(0f, 1f) else 0f
        }

        // Autocorrelation F0 estimator on voiced frames
        val minLag = (sampleRate / MAX_HZ).toInt().coerceAtLeast(1)
        val maxLag = (sampleRate / MIN_HZ).toInt().coerceAtMost(frameSize - 2)
        val pitchHz = FloatArray(frameCount)
        val voicedList = ArrayList<Float>(frameCount)

        for (f in 0 until frameCount) {
            if (rms[f] < silenceThreshold) continue
            val start = f * hop
            val end = (start + frameSize).coerceAtMost(samples.size)
            val len = end - start
            if (len <= maxLag + 1) continue

            var energy = 0.0
            for (k in 0 until len) {
                val s = samples[start + k]
                energy += s * s
            }
            if (energy < 1e-6) continue

            var bestLag = -1
            var bestCorr = 0.0
            for (lag in minLag..maxLag) {
                var corr = 0.0
                val upper = len - lag
                for (k in 0 until upper) {
                    corr += samples[start + k] * samples[start + k + lag]
                }
                val normCorr = corr / energy
                if (normCorr > bestCorr) {
                    bestCorr = normCorr
                    bestLag = lag
                }
            }
            if (bestLag > 0 && bestCorr >= 0.45) {
                val hz = sampleRate.toFloat() / bestLag.toFloat()
                pitchHz[f] = hz
                voicedList.add(hz)
            }
        }

        val medianHz = if (voicedList.isNotEmpty()) {
            voicedList.sort()
            voicedList[voicedList.size / 2]
        } else {
            0f
        }

        val energyBins = resampleAverage(normRms, bins)
        val pitchBins = resamplePitchSemitones(pitchHz, medianHz, bins)

        val refDurationMs = when {
            qariContour != null && qariContour.wordDurationsMs.isNotEmpty() ->
                qariContour.wordDurationsMs.sum().toLong()
            !qariWordTimings.isNullOrEmpty() -> {
                val firstStart = qariWordTimings.first().startMs
                val lastEnd = qariWordTimings.last().endMs
                (lastEnd - firstStart).toLong().coerceAtLeast(0L)
            }
            else -> 0L
        }

        val userForCompare = if (activeSpeechMs > 200L) activeSpeechMs else durationMs
        val ratio = if (refDurationMs > 300L && userForCompare > 200L) {
            userForCompare.toFloat() / refDurationMs.toFloat()
        } else {
            null
        }
        val verdict = ratio?.let { r ->
            when {
                r < 0.78f -> PaceVerdict.FASTER_THAN_QARI
                r > 1.28f -> PaceVerdict.SLOWER_THAN_QARI
                else -> PaceVerdict.BALANCED
            }
        }

        return VoiceContourAnalysis(
            durationMs = durationMs,
            activeSpeechMs = activeSpeechMs,
            energyBins = energyBins,
            pitchBins = pitchBins,
            paceRatio = ratio,
            verdict = verdict
        )
    }

    /** Generates normalized rhythmic envelope bars from Qari word timings when no contour pack exists yet. */
    fun qariRhythmFromWordTimings(timings: List<WordTimingSpan>, bins: Int = DEFAULT_BINS): List<Float> {
        if (timings.isEmpty() || bins <= 0) return emptyList()
        val start = timings.first().startMs.toFloat()
        val end = timings.last().endMs.toFloat().coerceAtLeast(start + 1f)
        val span = end - start
        return List(bins) { b ->
            val t = start + span * ((b + 0.5f) / bins.toFloat())
            val active = timings.any { t >= it.startMs && t <= it.endMs }
            if (active) 0.72f else 0.14f
        }
    }

    private fun resampleAverage(values: FloatArray, bins: Int): List<Float> {
        if (values.isEmpty()) return List(bins) { 0f }
        return List(bins) { b ->
            val lo = (b * values.size) / bins
            val hi = (((b + 1) * values.size) / bins).coerceAtLeast(lo + 1).coerceAtMost(values.size)
            var sum = 0f
            for (k in lo until hi) sum += values[k]
            (sum / (hi - lo)).coerceIn(0f, 1f)
        }
    }

    private fun resamplePitchSemitones(hzArr: FloatArray, medianHz: Float, bins: Int): List<Float> {
        if (hzArr.isEmpty() || medianHz <= 0f) return List(bins) { 0f }
        return List(bins) { b ->
            val lo = (b * hzArr.size) / bins
            val hi = (((b + 1) * hzArr.size) / bins).coerceAtLeast(lo + 1).coerceAtMost(hzArr.size)
            val voiced = ArrayList<Float>()
            for (k in lo until hi) {
                val hz = hzArr[k]
                if (hz > 0f) {
                    val semi = (12.0 * (ln(hz.toDouble() / medianHz.toDouble()) / ln(2.0))).toFloat()
                    voiced.add(semi.coerceIn(-12f, 12f))
                }
            }
            if (voiced.isEmpty()) {
                0f
            } else {
                voiced.sort()
                val med = voiced[voiced.size / 2]
                val norm = ((med + 12f) / 24f).coerceIn(0f, 1f)
                0.04f + norm * 0.96f
            }
        }
    }

    /** Utility for comparing two numeric ratios cleanly in UI copy. */
    fun percentDiffLabel(ratio: Float): Int = abs(((ratio - 1f) * 100f).toInt())
}
