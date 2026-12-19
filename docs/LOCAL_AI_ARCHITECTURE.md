# LUMA Local AI Architecture

## Decision

Replace the Gemini/API-key architecture with on-device inference. No user API key, account, subscription, or hosted inference provider is required.

## Runtime

Use [llama.cpp](https://github.com/ggml-org/llama.cpp) as the native Android inference runtime and GGUF as the model format. The upstream project documents an Android Kotlin/JNI example and ARM64 NDK builds.

The app must not bundle multi-gigabyte model weights inside the APK. Model files are downloaded on demand into app-private storage, with visible size, progress, pause/cancel, integrity validation, and delete controls.

## Initial model

- Repository: [Qwen/Qwen2.5-1.5B-Instruct-GGUF](https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF)
- File: `qwen2.5-1.5b-instruct-q4_k_m.gguf`
- Approximate download: 1.12 GB
- License shown by the model repository: Apache-2.0
- Initial context window should be conservative on mid-range phones; benchmark memory and generation speed before choosing defaults.

The model is a starting point, not a guarantee of high-end assistant quality. Device temperature, available RAM, Android background limits, and free storage affect performance.

## Product requirements

1. Chat works fully offline after the model has been downloaded.
2. First launch does not require an account or API key.
3. Model download is optional and user-initiated, with a clear storage warning.
4. Notes, tasks, and chat history remain local. They are never uploaded to a model provider.
5. Provide clear model loading, download, error, and low-storage states.
6. Add age-appropriate safety guidance and conservative handling of harmful requests. An open model license does not itself make model output suitable for every age.
7. Keep the existing Room database and Material 3 interface.

## Implementation status (in this branch)\n\n- Added the upstream llama.cpp Android JNI binding and Kotlin inference engine, pinned to commit `3e3b487943e5c9608533476ae7edf35f748074f8`.\n- Added an ARM64-only CMake build using the official llama.cpp source and common chat-template support.\n- Added an on-demand GGUF downloader with free-space checks, progress reporting, temporary-file cleanup, and GGUF magic validation.\n- Replaced Gemini chat and API-key settings with local inference; chat requests are not sent to an AI provider.\n- Limited the initial native context to 3072 tokens for mid-range devices.\n- CI/device testing is still required; this branch is not yet a verified release.\n\n## Migration plan

1. Integrate and build the native llama.cpp runtime for Android ARM64.
2. Add a model manager and resumable download/verification flow.
3. Replace Gemini chat calls with local token generation and bounded conversation context.
4. Remove the API-key settings screen and obsolete Gemini/key-store classes.
5. Run CI APK build and test installation, model loading, offline chat, memory pressure, and thermal behavior on target devices.

Do not mark the migration complete until native inference is working in the app. A model download screen without a working inference runtime is not an acceptable substitute.
