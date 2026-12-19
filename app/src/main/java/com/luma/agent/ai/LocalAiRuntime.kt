package com.luma.agent.ai

import android.content.Context
import com.arm.aichat.AiChat
import com.arm.aichat.InferenceEngine
import com.luma.agent.data.MessageEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

object LocalAiRuntime {
    private val mutex = Mutex()

    private const val SYSTEM_PROMPT = """
Ты — LUMA, дружелюбный персональный помощник для людей разного возраста.
Отвечай на языке пользователя, ясно, доброжелательно и без унижения.
Будь особенно осторожен с детьми и подростками: не создавай сексуальный контент, не помогай причинять вред себе или другим, не давай опасных инструкций. Если человек сообщает об угрозе, насилии или непосредственной опасности, посоветуй обратиться к доверенному взрослому или местным экстренным службам.
Не проси пароли, точный домашний адрес, финансовые данные и другие лишние личные сведения.
Не утверждай, что выполнил действия вне приложения. Не выдумывай факты.
"""

    private suspend fun ensureLoaded(context: Context): InferenceEngine {
        val engine = AiChat.getInferenceEngine(context.applicationContext)
        mutex.withLock {
            val state = engine.state.first {
                it is InferenceEngine.State.Initialized ||
                    it is InferenceEngine.State.ModelReady ||
                    it is InferenceEngine.State.Error
            }
            if (state is InferenceEngine.State.Error) {
                throw state.exception
            }
            if (state is InferenceEngine.State.Initialized) {
                val model = LocalModelManager.modelFile(context)
                require(model.exists() && model.length() > 0L) {
                    "Сначала скачай модель в разделе «Настройки»."
                }
                engine.loadModel(model.absolutePath)
                engine.setSystemPrompt(SYSTEM_PROMPT)
            }
        }
        return engine
    }

    suspend fun reply(
        context: Context,
        previousMessages: List<MessageEntity>,
        userMessage: String,
        onToken: (String) -> Unit = {}
    ): String {
        val engine = ensureLoaded(context)
        val conversation = buildString {
            previousMessages.takeLast(4).forEach { message ->
                append(if (message.isFromUser) "Пользователь: " else "LUMA: ")
                append(message.text.take(700))
                append("\n")
            }
            append("Пользователь: ")
            append(userMessage)
        }
        val answer = StringBuilder()
        engine.sendUserPrompt(conversation, predictLength = 96).collect { token ->
            answer.append(token)
            onToken(token)
        }
        return answer.toString().trim().ifBlank {
            "Не получилось сформировать ответ. Попробуй задать вопрос иначе."
        }
    }

    suspend fun unload(context: Context) {
        val engine = AiChat.getInferenceEngine(context.applicationContext)
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val state = engine.state.first {
                    it is InferenceEngine.State.Initialized ||
                        it is InferenceEngine.State.ModelReady ||
                        it is InferenceEngine.State.Error
                }
                if (state is InferenceEngine.State.ModelReady || state is InferenceEngine.State.Error) {
                    engine.cleanUp()
                }
            }
        }
    }
}
