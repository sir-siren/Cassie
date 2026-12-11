package com.cashcounter.ledger.domain.update.model

/**
 * Pure Kotlin semantic version parser & comparator (supports optional leading 'v' and pre-release tags).
 */
data class SemVer(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val preRelease: String = "",
) : Comparable<SemVer> {

    override fun compareTo(other: SemVer): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        if (patch != other.patch) return patch.compareTo(other.patch)
        return when {
            preRelease.isEmpty() && other.preRelease.isNotEmpty() -> 1
            preRelease.isNotEmpty() && other.preRelease.isEmpty() -> -1
            else -> preRelease.compareTo(other.preRelease)
        }
    }

    companion object {
        private val SEMVER_REGEX = Regex("""^[vV]?(\d+)\.(\d+)\.(\d+)(?:-([0-9A-Za-z.-]+))?(?:\+[0-9A-Za-z.-]+)?$""")

        fun parse(raw: String): SemVer? {
            val match = SEMVER_REGEX.matchEntire(raw.trim()) ?: return null
            val major = match.groupValues[1].toIntOrNull() ?: return null
            val minor = match.groupValues[2].toIntOrNull() ?: return null
            val patch = match.groupValues[3].toIntOrNull() ?: return null
            val pre = match.groupValues[4]
            return SemVer(major = major, minor = minor, patch = patch, preRelease = pre)
        }

        fun isNewer(candidateVersion: String, currentVersion: String): Boolean {
            val candidate = parse(candidateVersion) ?: return false
            val current = parse(currentVersion) ?: return false
            return candidate > current
        }
    }
}

/**
 * Metadata for an available GitHub Release containing an installable Android APK.
 */
data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseNotes: String,
    val apkName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val checksumUrl: String?,
    val htmlUrl: String,
    val publishedAt: String = "",
)

/**
 * Sealed UI state machine for in-app GitHub Release update checks and downloads.
 */
sealed interface UpdateState {
    data object Idle : UpdateState
    data object NotConfigured : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val currentVersion: String) : UpdateState
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateState
    data class Downloading(val release: ReleaseInfo, val progressPercent: Int) : UpdateState
    data class ReadyToInstall(
        val release: ReleaseInfo,
        val apkFilePath: String,
        val checksumVerified: Boolean,
    ) : UpdateState
    data class Error(val message: String) : UpdateState
}

/**
 * Pure Kotlin validation helpers for GitHub repository slugs, HTTPS download URLs, and SHA-256 digests.
 */
object UpdateValidator {
    private val REPO_SLUG_REGEX = Regex("""^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$""")
    private val SHA256_LINE_REGEX = Regex("""^([a-fA-F0-9]{64})\s+\*?(.+)$""")

    private val ALLOWED_GITHUB_HOSTS = setOf(
        "api.github.com",
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "uploads.github.com",
    )

    fun isValidRepoSlug(repoSlug: String): Boolean =
        REPO_SLUG_REGEX.matches(repoSlug.trim())

    fun isAllowedGitHubUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("https://", ignoreCase = true)) return false
        if (trimmed.any { it.isISOControl() || it.isWhitespace() || it == '\\' }) return false
        val withoutScheme = trimmed.substring(8)
        val authority = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        if (authority.isEmpty() || authority.contains('@')) return false
        val rawHost = authority.substringBefore(':').lowercase()
        val rawPort = authority.substringAfter(':', "")
        if (rawPort.isNotEmpty() && rawPort != "443") return false
        if (rawHost !in ALLOWED_GITHUB_HOSTS) return false

        val uri = runCatching { java.net.URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (uri.rawUserInfo != null) return false
        val parsedHost = uri.host?.lowercase() ?: return false
        if (uri.port != -1 && uri.port != 443) return false
        return parsedHost == rawHost && parsedHost in ALLOWED_GITHUB_HOSTS
    }

    fun parseExpectedSha256(checksumsContent: String, targetFileName: String): String? {
        val normalizedTarget = targetFileName.trim()
        if (normalizedTarget.isEmpty()) return null
        return checksumsContent
            .lineSequence()
            .map { it.trim() }
            .firstNotNullOfOrNull { line ->
                val match = SHA256_LINE_REGEX.matchEntire(line) ?: return@firstNotNullOfOrNull null
                val hash = match.groupValues[1].lowercase()
                val fileName = match.groupValues[2].trim().substringAfterLast('/')
                if (fileName == normalizedTarget) hash else null
            }
    }
}
