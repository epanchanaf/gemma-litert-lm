package com.sdkecuador.litertaiedge.data

/** Pinned LiteRT-LM artifacts; size and SHA-256 apply to downloads and imports. */
enum class GemmaModel(
    val label: String,
    val fileName: String,
    val revision: String,
    val sha256: String,
    val bytes: Long,
    val sizeLabel: String,
) {
    E2B("Gemma 4 E2B", "gemma-4-E2B-it.litertlm",
        "6e5c4f1e395deb959c494953478fa5cec4b8008f",
        "181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c",
        2_588_147_712L, "2,59 GB"),
    E4B("Gemma 4 E4B", "gemma-4-E4B-it.litertlm",
        "28299f30ee4d43294517a4ac93abd6163412f07f",
        "0b2a8980ce155fd97673d8e820b4d29d9c7d99b8fa6806f425d969b145bd52e0",
        3_659_530_240L, "3,66 GB");

    val url: String get() = "https://huggingface.co/litert-community/gemma-4-${name}-it-litert-lm/resolve/$revision/$fileName?download=true"

    // Preserve the integrity record of E2B installations from earlier app versions.
    fun preferenceKey(field: String): String = if (this == E2B) field else "${name}_$field"
}
