package com.example.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateControllerTest {

    @Test
    fun parseGithubReleaseJsonExtractsVersionAndApkAsset() {
        val sampleJson = """
            {
              "tag_name": "v1.0.3-b103",
              "name": "Ikhfa v1.0.3 (build 103)",
              "html_url": "https://github.com/hystericmoon/ikhfa/releases/tag/v1.0.3-b103",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "version.json",
                  "size": 120,
                  "browser_download_url": "https://github.com/hystericmoon/ikhfa/releases/download/v1.0.3-b103/version.json"
                },
                {
                  "id": 987654321,
                  "name": "ikhfa-v1.0.3.apk",
                  "size": 12345678,
                  "updated_at": "2026-12-15T10:00:00Z",
                  "browser_download_url": "https://github.com/hystericmoon/ikhfa/releases/download/v1.0.3-b103/ikhfa-v1.0.3.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = AppUpdateController.parseGithubReleaseJson(sampleJson)
        assertNotNull(parsed)
        assertEquals(103, parsed!!.versionCode)
        assertEquals("1.0.3", parsed.versionName)
        assertEquals(12345678L, parsed.apkSizeBytes)
        assertEquals(987654321L, parsed.assetId)
        assertEquals("2026-12-15T10:00:00Z", parsed.assetUpdatedAt)
        assertEquals(
            "https://github.com/hystericmoon/ikhfa/releases/download/v1.0.3-b103/ikhfa-v1.0.3.apk",
            parsed.apkUrl
        )

        val draftJson = sampleJson.replace("\"draft\": false", "\"draft\": true")
        assertNull(AppUpdateController.parseGithubReleaseJson(draftJson))
    }
}
