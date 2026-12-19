package com.kaspercito.data.repository

import com.kaspercito.domain.data.model.update.UpdateData
import com.kaspercito.kotlinytmusicscraper.models.makadimi.GithubResponse

private val stableTag = Regex("""v[0-9]+(?:\.[0-9]+){2}(?:-hf[0-9]*)?""")

/** Android and Windows publish independently. A Windows-only tag must not hide a ready APK. */
internal fun selectRelease(releases: List<GithubResponse>, android: Boolean): UpdateData? {
    val stable = releases.asSequence()
        .filter { it.draft == false && it.prerelease == false && stableTag.matches(it.tagName.orEmpty()) }
        .sortedWith(
            compareByDescending<GithubResponse> { it.versionPart(0) }
                .thenByDescending { it.versionPart(1) }
                .thenByDescending { it.versionPart(2) }
                .thenByDescending { it.publishedAt },
        )
        .map { release ->
            val tag = requireNotNull(release.tagName)
            val assets = release.assets.orEmpty().filterNotNull().filter {
                it.state == "uploaded" && (it.size ?: 0L) > 0L && !it.name.isNullOrBlank() &&
                    it.browserDownloadUrl == "https://github.com/kaspercito/MaKaDiMi/releases/download/$tag/${it.name}"
            }
            val asset = if (android) {
                assets.firstOrNull { it.name.equals("MaKaDiMi-${tag}-arm64.apk", true) }
                    ?: assets.firstOrNull { it.name.equals("MaKaDiMi-${tag}.apk", true) }
            } else {
                assets.firstOrNull { it.name == "MaKaDiMi-Windows-installer.zip" }
            }
            UpdateData(
                tagName = tag,
                releaseTime = release.publishedAt,
                body = release.body.orEmpty(),
                assetUrl = asset?.browserDownloadUrl,
                assetName = asset?.name,
                assetSize = asset?.size,
                assetDigest = asset?.digest,
            )
        }.toList()
    return stable.firstOrNull { it.assetUrl != null } ?: stable.firstOrNull()
}

private fun GithubResponse.versionPart(index: Int): Int =
    tagName.orEmpty().removePrefix("v").substringBefore('-').split('.')[index].toIntOrNull() ?: 0
