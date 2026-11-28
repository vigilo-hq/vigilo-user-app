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
import java.io.InputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

class MjpegStreamParser(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS) // Continuous stream
        .build()
) {
    /**
     * Connects to a Multipart MJPEG stream URL and emits decoded Bitmaps at live frame rate.
     * Uses zero-allocation chunked pointer scanning and reusable inBitmap decoding.
     */
    fun streamFrames(url: String): Flow<Bitmap> = flow {
        val request = Request.Builder()
            .url(url)
            .addHeader("Accept", "multipart/x-mixed-replace, image/jpeg, */*")
            .build()

        var response: okhttp3.Response? = null
        try {
            response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                throw IllegalStateException("Stream HTTP ${response.code}: ${response.message}")
            }
            val inputStream = response.body?.byteStream() ?: return@flow

            readMjpegStreamFast(inputStream) { bitmap ->
                emit(bitmap)
            }
        } finally {
            response?.close()
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun readMjpegStreamFast(
        inputStream: InputStream,
        onFrame: suspend (Bitmap) -> Unit
    ) {
        // Pre-allocated continuous ring buffer: 512 KB (plenty for high-def 1080p JPEG frames)
        val buffer = ByteArray(512 * 1024)
        var bufferLen = 0

        val decodeOptions = BitmapFactory.Options().apply {
            inMutable = true
            inPreferredConfig = Bitmap.Config.RGB_565 // 50% less RAM than ARGB_8888, 2x faster decode!
        }
        var reusableBitmap: Bitmap? = null

        while (coroutineContext.isActive) {
            val spaceLeft = buffer.size - bufferLen
            if (spaceLeft <= 0) {
                // Buffer overflow protection: reset buffer to avoid deadlock
                bufferLen = 0
                continue
            }

            val bytesRead = inputStream.read(buffer, bufferLen, minOf(spaceLeft, 32768))
            if (bytesRead == -1) break
            bufferLen += bytesRead

            // Fast pointer scan for JPEG delimiters: SOI (0xFF, 0xD8) and EOI (0xFF, 0xD9)
            var scanIndex = 0
            while (scanIndex < bufferLen - 1) {
                // Find SOI: 0xFF, 0xD8
                if (buffer[scanIndex] == 0xFF.toByte() && buffer[scanIndex + 1] == 0xD8.toByte()) {
                    val soiIndex = scanIndex
                    // Scan forward from SOI to find EOI: 0xFF, 0xD9
                    var eoiIndex = -1
                    var j = soiIndex + 2
                    while (j < bufferLen - 1) {
                        if (buffer[j] == 0xFF.toByte() && buffer[j + 1] == 0xD9.toByte()) {
                            eoiIndex = j + 1
                            break
                        }
                        j++
                    }

                    if (eoiIndex != -1) {
                        // Complete JPEG frame found from soiIndex to eoiIndex
                        val frameLen = eoiIndex - soiIndex + 1

                        // Attempt decode using recycled bitmap if dimensions match
                        if (reusableBitmap != null && !reusableBitmap!!.isRecycled) {
                            decodeOptions.inBitmap = reusableBitmap
                        }

                        val bitmap = try {
                            BitmapFactory.decodeByteArray(buffer, soiIndex, frameLen, decodeOptions)
                        } catch (_: IllegalArgumentException) {
                            // Dimension changed or inBitmap rejected: decode fresh
                            decodeOptions.inBitmap = null
                            BitmapFactory.decodeByteArray(buffer, soiIndex, frameLen, decodeOptions)
                        }

                        if (bitmap != null) {
                            reusableBitmap = bitmap
                            onFrame(bitmap)
                        }

                        // Shift remaining unparsed bytes to the beginning of the buffer in native memory
                        val remaining = bufferLen - (eoiIndex + 1)
                        if (remaining > 0) {
                            System.arraycopy(buffer, eoiIndex + 1, buffer, 0, remaining)
                        }
                        bufferLen = remaining
                        scanIndex = 0
                        continue
                    } else {
                        // SOI found, but EOI hasn't arrived yet.
                        // Discard any junk before SOI
                        if (soiIndex > 0) {
                            val remaining = bufferLen - soiIndex
                            System.arraycopy(buffer, soiIndex, buffer, 0, remaining)
                            bufferLen = remaining
                        }
                        break
                    }
                }
                scanIndex++
            }
        }
    }
}
