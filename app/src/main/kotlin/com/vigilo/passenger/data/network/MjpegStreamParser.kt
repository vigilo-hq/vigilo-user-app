package com.vigilo.passenger.data.network

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

class MjpegStreamParser(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS) // No read timeout for continuous MJPEG stream
        .build()
) {
    /**
     * Connects to a Multipart MJPEG stream URL and emits decoded Bitmaps at live frame rate.
     */
    fun streamFrames(url: String): Flow<Bitmap> = flow {
        val request = Request.Builder()
            .url(url)
            .addHeader("Accept", "multipart/x-mixed-replace, image/jpeg, */*")
            .build()

        var response: okhttp3.Response? = null
        try {
            response = client.newCall(request).execute()
            val inputStream = response.body?.byteStream() ?: return@flow

            readMjpegStream(inputStream) { bitmap ->
                emit(bitmap)
            }
        } finally {
            response?.close()
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun readMjpegStream(inputStream: InputStream, onFrame: suspend (Bitmap) -> Unit) {
        val buffer = ByteArray(16384)
        val frameBuffer = ByteArrayOutputStream()
        var inJpeg = false

        while (coroutineContext.isActive) {
            val bytesRead = inputStream.read(buffer)
            if (bytesRead == -1) break

            for (i in 0 until bytesRead) {
                val b = buffer[i]
                frameBuffer.write(b.toInt())

                val size = frameBuffer.size()
                if (!inJpeg && size >= 2) {
                    val bytes = frameBuffer.toByteArray()
                    // JPEG SOI Marker: 0xFF, 0xD8
                    if (bytes[size - 2] == 0xFF.toByte() && bytes[size - 1] == 0xD8.toByte()) {
                        inJpeg = true
                        frameBuffer.reset()
                        frameBuffer.write(0xFF)
                        frameBuffer.write(0xD8)
                    }
                } else if (inJpeg && size >= 2) {
                    val bytes = frameBuffer.toByteArray()
                    // JPEG EOI Marker: 0xFF, 0xD9
                    if (bytes[size - 2] == 0xFF.toByte() && bytes[size - 1] == 0xD9.toByte()) {
                        inJpeg = false
                        val jpegBytes = frameBuffer.toByteArray()
                        frameBuffer.reset()

                        val bitmap = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
                        if (bitmap != null) {
                            onFrame(bitmap)
                        }
                    }
                }
            }
        }
    }
}
