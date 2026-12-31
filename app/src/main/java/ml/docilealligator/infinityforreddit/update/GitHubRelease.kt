package ml.docilealligator.infinityforreddit.update

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject

internal data class ApkAsset(val name: String, val url: String, val size: Long)

internal data class GitHubRelease(
    val tag: String,
    val name: String,
    val body: String,
    val htmlUrl: String,
    val prerelease: Boolean,
    val draft: Boolean,
    val publishedAt: String,
    val assets: List<ApkAsset>,
) {
    fun apkFor(supportedAbis: List<String>): ApkAsset? {
        val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
        for (abi in supportedAbis) {
            apks.firstOrNull { it.name.startsWith("kontinuum-$abi-", ignoreCase = true) }?.let { return it }
        }
        return apks.firstOrNull { !abiMarker.containsMatchIn(it.name) }
    }

    companion object {
        // Never offer another architecture's split as a universal build.
        private val abiMarker = Regex(
            """(?:^|[-_.])(arm64(?:-v8a)?|armeabi(?:-v7a)?|x86(?:_64)?|mips(?:64)?|riscv64)(?:[-_.]|$)""",
            RegexOption.IGNORE_CASE,
        )

        fun parse(json: String): List<GitHubRelease> = JSONArray(json).objects().mapNotNull { release ->
            val url = release.httpsUrl("html_url") ?: return@mapNotNull null
            val tag = release.text("tag_name").trim().ifEmpty { return@mapNotNull null }
            val assets = release.optJSONArray("assets")?.objects()?.mapNotNull { asset ->
                asset.httpsUrl("browser_download_url")?.let {
                    ApkAsset(asset.text("name"), it, asset.optLong("size", 0L))
                }
            }.orEmpty()
            GitHubRelease(
                tag, release.text("name"), release.text("body"), url,
                release.optBoolean("prerelease"), release.optBoolean("draft"),
                release.text("published_at"), assets,
            )
        }

        private fun JSONArray.objects() = (0 until length()).mapNotNull { optJSONObject(it) }
        private fun JSONObject.text(key: String) = opt(key) as? String ?: ""
        private fun JSONObject.httpsUrl(key: String) =
            text(key).takeIf { it.toHttpUrlOrNull()?.isHttps == true }
    }
}

internal fun List<GitHubRelease>.latestUpdate(
    installed: String,
    includePrereleases: Boolean,
): GitHubRelease? {
    val current = requireNotNull(ReleaseVersion.parse(installed))
    return asSequence()
        .filter { !it.draft && (includePrereleases || !it.prerelease) }
        .mapNotNull { release -> ReleaseVersion.parse(release.tag)?.let { it to release } }
        .filter { (version, _) -> version > current }
        .maxByOrNull { (version, _) -> version }?.second
}

/** Numeric components are zero-padded for comparison. Local build markers do not affect precedence. */
internal class ReleaseVersion private constructor(
    private val numbers: List<Int>,
    private val prerelease: List<String>,
) : Comparable<ReleaseVersion> {
    override fun compareTo(other: ReleaseVersion): Int {
        for (i in 0 until maxOf(numbers.size, other.numbers.size)) {
            val diff = (numbers.getOrNull(i) ?: 0).compareTo(other.numbers.getOrNull(i) ?: 0)
            if (diff != 0) return diff
        }
        if (prerelease.isEmpty() || other.prerelease.isEmpty()) {
            return prerelease.isEmpty().compareTo(other.prerelease.isEmpty())
        }
        for (i in 0 until minOf(prerelease.size, other.prerelease.size)) {
            val a = prerelease[i]
            val b = other.prerelease[i]
            val left = a.toIntOrNull()
            val right = b.toIntOrNull()
            val diff = when {
                left == null && right == null -> a.compareTo(b)
                left == null -> 1
                right == null -> -1
                else -> left.compareTo(right)
            }
            if (diff != 0) return diff
        }
        return prerelease.size.compareTo(other.prerelease.size)
    }

    companion object {
        private val pattern = Regex("""[vV]?(\d+(?:\.\d+)+)(?:-([\w-]+(?:\.[\w-]+)*))?""")
        private val localBuild = Regex("""(?:-(?:debug|dirty))+$""")

        fun parse(value: String): ReleaseVersion? {
            val version = value.trim().substringBefore('+').replace(localBuild, "")
            val (core, suffix) = pattern.matchEntire(version)?.destructured ?: return null
            val numbers = core.split('.').map { it.toIntOrNull() ?: return null }
            return ReleaseVersion(numbers, if (suffix.isEmpty()) emptyList() else suffix.split('.'))
        }
    }
}
