package com.kaspercito.data.repository

import com.kaspercito.kotlinytmusicscraper.models.makadimi.Asset
import com.kaspercito.kotlinytmusicscraper.models.makadimi.GithubResponse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReleaseSelectionTest {
    private fun release(tag: String, name: String = "MaKaDiMi-$tag-arm64.apk") = GithubResponse(
        tagName = tag, draft = false, prerelease = false,
        assets = listOf(Asset(
            name = name, state = "uploaded", size = 123L,
            browserDownloadUrl = "https://github.com/kaspercito/MaKaDiMi/releases/download/$tag/$name",
        )),
    )

    @Test
    fun independentUploads() {
        val releases = listOf(release("v2.5.1"), release("v2.6.0", "MaKaDiMi-Windows-installer.zip"))
        assertEquals("v2.5.1", selectRelease(releases, android = true)?.tagName)
        assertEquals("v2.6.0", selectRelease(releases, android = false)?.tagName)
        assertEquals("v2.6.0", selectRelease(releases + release("v2.6.0"), android = true)?.tagName)
    }

    @Test
    fun ignoreDraftsPreviewsAndInvalidFiles() {
        val candidate = release("v2.8.0")
        val apk = requireNotNull(candidate.assets?.first())
        val invalid = listOf(candidate.copy(draft = true), candidate.copy(prerelease = true),
            candidate.copy(assets = listOf(apk.copy(size = 0L), apk.copy(state = "starter"),
                apk.copy(browserDownloadUrl = "https://example.com/fake.apk"))))
        assertNull(selectRelease(invalid, android = true)?.assetUrl)
        assertNull(selectRelease(emptyList(), android = true))
        assertEquals("v2.5.1", selectRelease(invalid + release("v2.5.1"), android = true)?.tagName)
    }

    @Test
    fun highestVersionEvenWhenAnOldBuildIsRepublished() {
        val releases = listOf(release("v2.9.9").copy(publishedAt = "2026-12-18"),
            release("v2.10.0").copy(publishedAt = "2026-12-17"))
        assertEquals("v2.10.0", selectRelease(releases, android = true)?.tagName)
    }
}
