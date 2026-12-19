package com.kaspercito.domain.data.model.update

data class UpdateData(
    val tagName: String,
    val releaseTime: String?,
    val body: String,
    /** Archivo de la plataforma actual. Puede faltar mientras se publica. */
    val assetUrl: String? = null,
    val assetName: String? = null,
    val assetSize: Long? = null,
    val assetDigest: String? = null,
)