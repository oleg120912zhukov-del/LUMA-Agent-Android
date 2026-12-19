# Third-party notices

## llama.cpp

LUMA uses the Android JNI example and native inference runtime from [ggml-org/llama.cpp](https://github.com/ggml-org/llama.cpp), pinned to commit `3e3b487943e5c9608533476ae7edf35f748074f8`.

The upstream project is distributed under the MIT License. See the upstream repository's `LICENSE` file.

## Qwen2.5-1.5B-Instruct GGUF

The optional downloadable model is [Qwen/Qwen2.5-1.5B-Instruct-GGUF](https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF), file `qwen2.5-1.5b-instruct-q4_k_m.gguf`. The model repository identifies the model as Apache-2.0 licensed. See its `LICENSE` file and model card for the applicable terms.

Model weights are not bundled into the application APK. Users download them on demand from the model publisher's Hugging Face repository.
