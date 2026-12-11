package com.cashcounter.ledger.domain

import com.cashcounter.ledger.domain.update.model.SemVer
import com.cashcounter.ledger.domain.update.model.UpdateValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateDomainTest {

    @Test
    fun semVerParsesAndComparesCorrectly() {
        assertTrue(SemVer.isNewer("v2.4.0", "2.3.0"))
        assertTrue(SemVer.isNewer("2.4.1", "2.4.0"))
        assertTrue(SemVer.isNewer("3.0.0", "2.9.9"))
        assertTrue(SemVer.isNewer("2.4.0", "2.4.0-rc.1"))
        assertFalse(SemVer.isNewer("2.4.0", "2.4.0"))
        assertFalse(SemVer.isNewer("2.3.9", "2.4.0"))
        assertFalse(SemVer.isNewer("not-a-version", "2.4.0"))
    }

    @Test
    fun repoSlugValidationRejectsInjectionAndAllowsValidOwnerRepo() {
        assertTrue(UpdateValidator.isValidRepoSlug("octocat/caisse"))
        assertTrue(UpdateValidator.isValidRepoSlug("My-Org_1/Caisse.Android"))
        assertFalse(UpdateValidator.isValidRepoSlug(""))
        assertFalse(UpdateValidator.isValidRepoSlug("only-owner"))
        assertFalse(UpdateValidator.isValidRepoSlug("owner/repo/extra"))
        assertFalse(UpdateValidator.isValidRepoSlug("owner/repo?foo=bar"))
        assertFalse(UpdateValidator.isValidRepoSlug("https://github.com/owner/repo"))
    }

    @Test
    fun downloadUrlAllowlistBlocksHttpNonGitHubAndUserInfoSpoofing() {
        assertTrue(
            UpdateValidator.isAllowedGitHubUrl(
                "https://github.com/octocat/caisse/releases/download/v2.4.0/caisse-v2.4.0-release.apk",
            ),
        )
        assertTrue(
            UpdateValidator.isAllowedGitHubUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/12345",
            ),
        )
        assertTrue(
            UpdateValidator.isAllowedGitHubUrl(
                "https://release-assets.githubusercontent.com/asset.apk",
            ),
        )
        assertFalse(UpdateValidator.isAllowedGitHubUrl("http://github.com/octocat/caisse/app.apk"))
        assertFalse(UpdateValidator.isAllowedGitHubUrl("https://evil.example.com/app.apk"))
        assertFalse(UpdateValidator.isAllowedGitHubUrl("https://github.com@evil.example.com/app.apk"))
        assertFalse(UpdateValidator.isAllowedGitHubUrl("https://api.github.com\\@evil.example.com/app.apk"))
        assertFalse(UpdateValidator.isAllowedGitHubUrl("https://github.com/octocat/caisse/app.apk\r\nX-Inject: 1"))
        assertFalse(UpdateValidator.isAllowedGitHubUrl("https://github.com/octocat/caisse/app .apk"))
        assertFalse(UpdateValidator.isAllowedGitHubUrl("https://127.0.0.1/app.apk"))
        assertFalse(UpdateValidator.isAllowedGitHubUrl("https://github.com:8443/app.apk"))
        assertTrue(UpdateValidator.isAllowedGitHubUrl("https://github.com:443/octocat/caisse/app.apk"))
    }

    @Test
    fun sha256ParserExtractsMatchingApkDigest() {
        val sampleSums = """
            3a2cf6b6267e142062766400640a23bca7e6996a89a38227da04367dde5c98b8  caisse-v2.4.0-release.apk
            f7f651df573bc289c69a24ecd5a89bae49f5d55fb80f28fc5e5ca3e6f38959a1  caisse-v2.4.0-release.aab
        """.trimIndent()

        assertEquals(
            "3a2cf6b6267e142062766400640a23bca7e6996a89a38227da04367dde5c98b8",
            UpdateValidator.parseExpectedSha256(sampleSums, "caisse-v2.4.0-release.apk"),
        )
        assertNull(UpdateValidator.parseExpectedSha256(sampleSums, "missing.apk"))
    }
}
