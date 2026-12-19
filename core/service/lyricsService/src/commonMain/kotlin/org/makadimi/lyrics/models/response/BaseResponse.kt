package org.makadimi.lyrics.models.response

import kotlinx.serialization.Serializable

@Serializable
data class BaseResponse<T>(
    val success: Boolean = false,
    val error: ErrorResponse? = null,
    val data: T? = null,
)