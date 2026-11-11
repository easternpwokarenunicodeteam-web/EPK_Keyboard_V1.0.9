package com.EPKUT.epkkeyboard

import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class GenerateSoundResourceTest {

    @Test
    fun generateKeyClickWav() {
        val sampleRate = 44100
        val durationSec = 0.012 // 12 ms
        val numSamples = (sampleRate * durationSec).toInt()

        val pcmData = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val decay = Math.exp(-t * 550.0)
            val freq = 1300.0 - (t * 30000.0)
            val wave = Math.sin(2.0 * Math.PI * freq * t)
            val sampleVal = (wave * decay * 20000.0).toInt().coerceIn(-32768, 32767)
            pcmData[i] = sampleVal.toShort()
        }

        val subchunk2Size = numSamples * 2
        val chunkSize = 36 + subchunk2Size

        val buffer = ByteBuffer.allocate(44 + subchunk2Size)
        buffer.order(ByteOrder.LITTLE_ENDIAN)

        // RIFF header
        buffer.put("RIFF".toByteArray())
        buffer.putInt(chunkSize)
        buffer.put("WAVE".toByteArray())

        // fmt chunk
        buffer.put("fmt ".toByteArray())
        buffer.putInt(16) // Subchunk1Size
        buffer.putShort(1.toShort()) // AudioFormat (1 = PCM)
        buffer.putShort(1.toShort()) // NumChannels (1 = Mono)
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * 2) // ByteRate
        buffer.putShort(2.toShort()) // BlockAlign
        buffer.putShort(16.toShort()) // BitsPerSample

        // data chunk
        buffer.put("data".toByteArray())
        buffer.putInt(subchunk2Size)

        for (s in pcmData) {
            buffer.putShort(s)
        }

        val rawDir = File("src/main/res/raw")
        if (!rawDir.exists()) {
            rawDir.mkdirs()
        }
        val wavFile = File(rawDir, "key_click.wav")
        wavFile.writeBytes(buffer.array())
        println("Generated key_click.wav at: ${wavFile.absolutePath}, size: ${wavFile.length()} bytes")
    }
}
