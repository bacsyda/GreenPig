package com.dat.greenpig

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Updater {
    data class Info(val build: Int, val url: String, val notes: String)

    /** Hỏi GitHub Releases bản mới nhất; trả về null nếu không có bản mới hoặc lỗi mạng. */
    suspend fun check(): Info? = withContext(Dispatchers.IO) {
        runCatching {
            if (BuildConfig.GITHUB_REPO.isBlank()) return@runCatching null
            val c = URL("https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest")
                .openConnection() as HttpURLConnection
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.connectTimeout = 10000
            c.readTimeout = 10000
            val o = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val n = o.getString("tag_name").removePrefix("build-").toIntOrNull() ?: return@runCatching null
            val assets = o.getJSONArray("assets")
            var url: String? = null
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.getString("name").endsWith(".apk")) url = a.getString("browser_download_url")
            }
            if (url == null || n <= BuildConfig.VERSION_CODE) null else Info(n, url, o.optString("body"))
        }.getOrNull()
    }

    suspend fun download(ctx: Context, url: String, onProgress: (Int) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
        val out = File(dir, "update.apk")
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 30000
        val total = c.contentLengthLong
        c.inputStream.use { input ->
            out.outputStream().use { os ->
                val buf = ByteArray(64 * 1024)
                var done = 0L
                while (true) {
                    val r = input.read(buf)
                    if (r < 0) break
                    os.write(buf, 0, r)
                    done += r
                    if (total > 0) onProgress((done * 100 / total).toInt().coerceAtMost(99))
                }
            }
        }
        onProgress(100)
        out
    }

    /** Mở trình cài đặt; nếu chưa cấp quyền "cài app không rõ nguồn" thì mở trang cấp quyền. */
    fun install(ctx: Context, apk: File) {
        if (!ctx.packageManager.canRequestPackageInstalls()) {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", apk)
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
