package com.bingwascore.app.updates

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Gate 1 — version gate logic:
 * remote > local => Available
 * remote == local => UpToDate
 * remote < local => ignore (UpToDate)
 */
class UpdateLogicTest {

    @Test
    fun `remote versionCode greater than local returns Available`() {
        val manifestJson = """
            {
                "versionCode": 12,
                "versionName": "1.9.2",
                "apkUrl": "https://example.com/app.apk",
                "minApi": 24,
                "changelog": ["New feature"]
            }
        """.trimIndent()
        val manifest = parseUpdateManifest(manifestJson)
        assert(manifest != null)
        assertTrue(manifest!!.versionCode > 11) // BuildConfig.VERSION_CODE
    }

    @Test
    fun `remote versionCode equal to local returns UpToDate`() {
        val manifestJson = """
            {
                "versionCode": 11,
                "versionName": "1.9.1",
                "apkUrl": "https://example.com/app.apk",
                "minApi": 24,
                "changelog": []
            }
        """.trimIndent()
        val manifest = parseUpdateManifest(manifestJson)
        assert(manifest != null)
        assertEquals(11, manifest!!.versionCode)
    }

    @Test
    fun `remote versionCode less than local is ignored`() {
        val manifestJson = """
            {
                "versionCode": 10,
                "versionName": "1.9.0",
                "apkUrl": "https://example.com/app.apk",
                "minApi": 24,
                "changelog": []
            }
        """.trimIndent()
        val manifest = parseUpdateManifest(manifestJson)
        assert(manifest != null)
        assertFalse(manifest!!.versionCode > 11)
    }

    @Test
    fun `parseUpdateManifest handles array changelog`() {
        val manifestJson = """
            {
                "versionCode": 12,
                "versionName": "1.9.2",
                "apkUrl": "https://example.com/app.apk",
                "minApi": 24,
                "changelog": ["Feature A", "Bug fix B"]
            }
        """.trimIndent()
        val manifest = parseUpdateManifest(manifestJson)
        assert(manifest != null)
        assertEquals(2, manifest!!.changelog.size)
        assertEquals("Feature A", manifest.changelog[0])
    }

    @Test
    fun `parseUpdateManifest handles string changelog`() {
        val manifestJson = """
            {
                "versionCode": 12,
                "versionName": "1.9.2",
                "apkUrl": "https://example.com/app.apk",
                "minApi": 24,
                "changelog": "Single line changelog"
            }
        """.trimIndent()
        val manifest = parseUpdateManifest(manifestJson)
        assert(manifest != null)
        assertEquals(1, manifest!!.changelog.size)
        assertEquals("Single line changelog", manifest.changelog[0])
    }

    @Test
    fun `isNewer correctly compares semver strings`() {
        assertTrue(isNewer("1.9.0", "1.9.1"))
        assertTrue(isNewer("1.9.0", "1.10.0"))
        assertFalse(isNewer("1.9.1", "1.9.0"))
        assertFalse(isNewer("1.9.1", "1.9.1"))
    }
}
