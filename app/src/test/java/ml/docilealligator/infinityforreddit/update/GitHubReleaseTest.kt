package ml.docilealligator.infinityforreddit.update

import android.app.Application
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class GitHubReleaseTest {
    private val stable = GitHubRelease("8.4.2", "", "", "", false, false, "", emptyList())
    private val beta = stable.copy(tag = "v8.5.0-beta.2", prerelease = true)

    private fun version(text: String) = requireNotNull(ReleaseVersion.parse(text))

    @Test
    fun comparesAllNumericComponentsAndPadsWithZeros() {
        assertTrue(version("v8.4.1.1") > version("8.4.1"))
        assertTrue(version("8.4.1.10") > version("8.4.1.9"))
        assertTrue(version("8.10.0") > version("8.9.99.99"))
        assertEquals(0, version("8.4.1.0").compareTo(version("V8.4.1")))
    }

    @Test
    fun localMarkersAndMetadataDoNotCauseRepeatPrompts() {
        for (local in listOf("8.4.2-debug", "8.4.2-dirty", "8.4.2-debug-dirty", "v8.4.2+build.5")) {
            assertNull(listOf(stable).latestUpdate(local, true))
        }
    }

    @Test
    fun prereleaseIdentifiersFollowSemanticPrecedence() {
        val ordered = listOf("beta", "beta.1", "beta.2-debug", "beta.10", "beta.dev", "rc.1")
            .map { version("8.4.2-$it") } + version("8.4.2")
        ordered.zipWithNext { a, b -> assertTrue(a < b) }
    }

    @Test
    fun rejectsMalformedTagsAndSkipsOldReleases() {
        for (bad in listOf("", "latest", "v1..1", "8.4.x", "beta8.5", "8.4.9-")) {
            assertNull(ReleaseVersion.parse(bad))
        }
        assertNull(listOf(stable, stable.copy(tag = "latest")).latestUpdate("8.4.3", true))
    }

    @Test
    fun ignoresDraftsAndSelectsHighestEligibleVersionIndependentOfOrder() {
        val all = listOf(stable.copy(tag = "99.0.0", draft = true), stable, beta, stable.copy(tag = "8.4.1"))
        assertEquals(stable, all.latestUpdate("8.4.1.1", false))
        assertEquals(beta, all.latestUpdate("8.4.1.1", true))
        assertNull(all.latestUpdate("8.4.2", false))
        assertNull(emptyList<GitHubRelease>().latestUpdate("8.4.2", true))
    }

    private fun asset(name: String) = ApkAsset(name, "https://github.com/$name", 123)
    private val arm = asset("kontinuum-armeabi-v7a-8.4.2.apk")
    private val arm64 = asset("kontinuum-arm64-v8a-8.4.2-dirty.apk")
    private val universal = asset("kontinuum-universal-8.4.2.apk")

    @Test
    fun prefersDeviceAbiOrderOverAssetOrderAndUniversal() {
        val release = stable.copy(assets = listOf(universal, arm, arm64))
        assertEquals(arm64, release.apkFor(listOf("arm64-v8a", "armeabi-v7a")))
        assertEquals(arm, release.apkFor(listOf("armeabi-v7a", "arm64-v8a")))
        assertEquals(arm, release.copy(assets = listOf(arm)).apkFor(listOf("arm64-v8a", "armeabi-v7a")))
        assertEquals(universal, release.apkFor(listOf("x86_64")))
    }

    @Test
    fun acceptsUnsplitApksAndRejectsOtherSplitsAndChecksums() {
        val unsplit = asset("kontinuum-8.4.2.apk")
        val release = stable.copy(assets = listOf(arm, asset(arm64.name + ".sha256"), asset("kontinuum-x86_64-8.apk")))
        assertNull(release.apkFor(listOf("arm64-v8a")))
        assertEquals(unsplit, release.copy(assets = release.assets + unsplit).apkFor(emptyList()))
    }

    @Test
    fun parsesReleaseMetadataAndSkipsUnusableAssetsAndLinks() {
        val json = """
            [
              {"tag_name":"v9.0.0", "name":"Autumn", "body":"Line one\nLine two",
               "html_url":"https://github.com/release", "prerelease":true, "draft":false,
               "published_at":"2025-09-01T04:00:00Z", "assets":[
                  {"name":"app.apk","browser_download_url":"https://github.com/app.apk","size":3000000000},
                  {"name":"bad.apk","browser_download_url":"file:///tmp/path.apk"},
                  null
               ]},
              {"tag_name":"v9.0.1", "draft":true, "body":null, "name":null, "html_url":"https://github.com/next"},
              {"tag_name":"broken", "html_url":"intent://example"},
              null
            ]
        """
        val releases = GitHubRelease.parse(json)
        assertEquals(2, releases.size)
        assertEquals(
            GitHubRelease(
                "v9.0.0", "Autumn", "Line one\nLine two", "https://github.com/release", true,
                false, "2025-09-01T04:00:00Z", listOf(ApkAsset("app.apk", "https://github.com/app.apk", 3000000000L)),
            ), releases.first(),
        )
        assertTrue(releases.last().draft)
        assertEquals("", releases.last().body)
        assertTrue(releases.last().assets.isEmpty())
        assertEquals("https://github.com/next", releases.last().htmlUrl)
    }

    @Test(expected = JSONException::class)
    fun malformedApiResponsesAreErrors() {
        GitHubRelease.parse("""{"message":"rate limit"}""")
    }
}
