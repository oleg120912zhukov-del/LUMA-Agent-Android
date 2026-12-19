package com.luma.agent.ai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

object LocalModelManager {
    const val MODEL_NAME = "Qwen2.5 1.5B · Q4_K_M"
    const val MODEL_SIZE_LABEL = "около 1,12 ГБ"
    private const val FILE_NAME = "qwen2.5-1.5b-instruct-q4_k_m.gguf"
    private const val MIN_VALID_SIZE = 700_000_000L
    private const val DOWNLOAD_URL =
        "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf?download=true"

    fun modelFile(context: Context): File {
        val directory = File(context.filesDir, "models")
        if (!directory.exists()) directory.mkdirs()
        return File(directory, FILE_NAME)
    }

    suspend fun download(
        context: Context,
        onProgress: (downloaded: Long, total: Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val destination = modelFile(context)
        val partial = File(destination.parentFile, "$FILE_NAME.part")
        require(context.filesDir.usableSpace > 1_500_000_000L) {
            "Для модели нужно освободить не менее 1,5 ГБ во внутренней памяти."
        }
        val connection = (URL(DOWNLOAD_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 30_000
            readTimeout = 60_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "LUMA-Agent-Android")
        }
        try {
            connection.connect()
            val status = connection.responseCode
            check(status in 200..299) { "Не удалось скачать модель (HTTP $status)." }
            val total = connection.contentLengthLong
            var downloaded = 0L
            connection.inputStream.buffered().use { input ->
                FileOutputStream(partial).buffered().use { output ->
                    val buffer = ByteArray(1024 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        downloaded += count
                        onProgress(downloaded, total)
                    }
                    output.flush()
                }
            }
            require(partial.length() >= MIN_VALID_SIZE) {
                "Скачанный файл слишком мал или повреждён. Попробуй ещё раз."
            }
            FileInputStream(partial).use { input ->
                val magic = ByteArray(4)
                require(input.read(magic) == 4 && magic.contentEquals(byteArrayOf(0x47, 0x47, 0x55, 0x46))) {
                    "Файл не является моделью GGUF."
                }
            }
            if (destination.exists()) destination.delete()
            check(partial.renameTo(destination)) { "Не удалось сохранить модель на устройстве." }
            destination
        } catch (error: Exception) {
            partial.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }

    fun delete(context: Context) {
        modelFile(context).delete()
    }
}
