package com.greeac.remote.domain.model

enum class GreeProfile(
    val displayName: String,
    val description: String,
    val modelAFlag: Boolean,
    val byte3Signature: Int,
    val byte5Signature: Int
) {
    YAN1F1(
        displayName = "YAN1F1",
        description = "Gree YAN1F1 (Exclusivo)",
        modelAFlag = true,
        byte3Signature = 0x50,
        byte5Signature = 0x00
    );

    companion object {
        fun fromNameOrDefault(@Suppress("UNUSED_PARAMETER") name: String?): GreeProfile = YAN1F1
    }
}
