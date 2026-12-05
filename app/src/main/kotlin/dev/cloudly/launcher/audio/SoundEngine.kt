package dev.cloudly.launcher.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.compositionLocalOf
import dev.cloudly.launcher.settings.SoundProfile
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

val LocalSoundEngine = compositionLocalOf<SoundEngine?> { null }

class SoundEngine(private val context: Context) {

    private enum class Effect { TAP, POP, BLIP, CHIME }

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val ids = mutableMapOf<Effect, Int>()
    private val loaded: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    var enabled: Boolean = true
    var profile: SoundProfile = SoundProfile.CRISP
    var volume: Float = 0.65f

    init {
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) loaded += sampleId
        }
        Effect.entries.forEach { effect ->
            ids[effect] = pool.load(writeWav(effect), 1)
        }
    }

    fun playTap() {
        val effect = when (profile) {
            SoundProfile.CRISP -> Effect.TAP
            SoundProfile.SOFT_POP -> Effect.POP
            SoundProfile.ARCADE_8BIT -> Effect.BLIP
            SoundProfile.MUTED -> return
        }
        play(effect)
    }

    fun playPop() = play(Effect.POP)

    fun playArcadeBlip() = play(Effect.BLIP)

    fun playChime() = play(Effect.CHIME)

    fun release() {
        runCatching { pool.release() }
    }

    private fun play(effect: Effect) {
        if (!enabled || profile == SoundProfile.MUTED) return
        val id = ids[effect] ?: return
        val level = volume.coerceIn(0f, 1f)
        if (level <= 0f) return
        runCatching { pool.play(id, level, level, 1, 0, 1f) }
    }

    private fun render(effect: Effect): ShortArray = when (effect) {
        Effect.TAP -> tone(8) { progress, time ->
            val envelope = exp(-progress * 6f)
            (sin((2 * PI * 1600 * time).toFloat()) + 0.35f * sin((2 * PI * 3200 * time).toFloat())) * envelope * 0.5f
        }
        Effect.POP -> tone(18) { progress, time ->
            val duration = 0.018f
            val phase = 2 * PI * (300f * time + (900f * time * time) / (2f * duration))
            sin(phase.toFloat()) * sin((PI * progress.coerceIn(0f, 1f)).toFloat()) * 0.55f
        }
        Effect.BLIP -> tone(24) { progress, time ->
            val envelope = exp(-progress * 3f)
            val raw = sin((2 * PI * 880 * time).toFloat())
            val square = if (raw >= 0f) 1f else -1f
            (square * 0.6f + raw * 0.4f) * envelope * 0.4f
        }
        Effect.CHIME -> tone(65) { progress, time ->
            val envelope = exp(-progress * 3.2f)
            (sin((2 * PI * 880 * time).toFloat()) * 0.5f + sin((2 * PI * 1320 * time).toFloat()) * 0.3f +
                sin((2 * PI * 1760 * time).toFloat()) * 0.2f) * envelope * 0.4f
        }
    }

    private fun tone(durationMs: Int, block: (progress: Float, time: Float) -> Float): ShortArray {
        val sampleRate = SAMPLE_RATE
        val count = (sampleRate * durationMs / 1000f).toInt().coerceAtLeast(1)
        val data = ShortArray(count)
        for (index in 0 until count) {
            val time = index / sampleRate.toFloat()
            val progress = index / count.toFloat()
            val value = block(progress, time).coerceIn(-1f, 1f)
            data[index] = (value * Short.MAX_VALUE).toInt().toShort()
        }
        return data
    }

    private fun writeWav(effect: Effect): String {
        val samples = render(effect)
        val file = File(context.cacheDir, "miniui_sound_${effect.name.lowercase()}.wav")
        val dataSize = samples.size * 2
        val header = ByteArray(44)
        fun putInt(offset: Int, value: Int) {
            header[offset] = (value and 0xFF).toByte()
            header[offset + 1] = ((value shr 8) and 0xFF).toByte()
            header[offset + 2] = ((value shr 16) and 0xFF).toByte()
            header[offset + 3] = ((value shr 24) and 0xFF).toByte()
        }
        fun putShort(offset: Int, value: Int) {
            header[offset] = (value and 0xFF).toByte()
            header[offset + 1] = ((value shr 8) and 0xFF).toByte()
        }
        "RIFF".forEachIndexed { index, char -> header[index] = char.code.toByte() }
        putInt(4, 36 + dataSize)
        "WAVE".forEachIndexed { index, char -> header[8 + index] = char.code.toByte() }
        "fmt ".forEachIndexed { index, char -> header[12 + index] = char.code.toByte() }
        putInt(16, 16)
        putShort(20, 1)
        putShort(22, 1)
        putInt(24, SAMPLE_RATE)
        putInt(28, SAMPLE_RATE * 2)
        putShort(32, 2)
        putShort(34, 16)
        "data".forEachIndexed { index, char -> header[36 + index] = char.code.toByte() }
        putInt(40, dataSize)
        file.outputStream().use { stream ->
            stream.write(header)
            val buffer = ByteArray(dataSize)
            samples.forEachIndexed { index, sample ->
                val value = sample.toInt()
                buffer[index * 2] = (value and 0xFF).toByte()
                buffer[index * 2 + 1] = ((value shr 8) and 0xFF).toByte()
            }
            stream.write(buffer)
        }
        return file.absolutePath
    }

    private companion object {
        const val SAMPLE_RATE = 22050
    }
}
