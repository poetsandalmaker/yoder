package com.yoder.update

import org.json.JSONException
import org.json.JSONObject

/** One published release: what it calls itself, what that means, and where the APK is. */
data class Release(
    val tag: String,
    val code: Int,
    val assetUrl: String,
    val size: Long,
) {
    /** "858 MB" — the dialog names the download, so this has to read like a size */
    fun sizeLabel(): String = when {
        size >= 1_000_000_000 -> String.format("%.1f GB", size / 1_000_000_000.0)
        size >= 1_000_000 -> String.format("%d MB", (size + 500_000) / 1_000_000)
        else -> String.format("%d kB", (size + 500) / 1_000)
    }
}

/**
 * The releases API answers with far more than we need. A body we cannot read is not an error the
 * driver should see — it means "nothing to offer", so this returns null rather than throwing.
 */
object ReleaseJson {
    fun parse(body: String): Release? {
        val json = try {
            JSONObject(body)
        } catch (_: JSONException) {
            return null
        }

        val tag = json.optString("tag_name", "")
        val code = UpdateVersion.codeOf(tag) ?: return null

        val assets = json.optJSONArray("assets") ?: return null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name", "")
            if (!name.endsWith(".apk", ignoreCase = true)) continue
            val url = asset.optString("browser_download_url", "")
            if (url.isEmpty()) continue
            return Release(tag, code, url, asset.optLong("size", 0L))
        }
        return null
    }
}
