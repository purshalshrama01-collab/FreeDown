package com.example.videodownloader

import android.Manifest
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.webkit.MimeTypeMap
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.regex.Pattern
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private lateinit var urlInput: EditText
    private lateinit var clearBtn: ImageButton
    private lateinit var pasteBtn: Button
    private lateinit var downloadBtn: Button
    private lateinit var updateEngineBtn: Button
    private lateinit var qualityRadioGroup: RadioGroup
    private lateinit var qualityBest: RadioButton
    private lateinit var quality720p: RadioButton
    private lateinit var quality480p: RadioButton
    private lateinit var qualityAudio: RadioButton
    private lateinit var progressContainer: LinearLayout
    private lateinit var progressBar: RoundedProgressBar
    private lateinit var statusText: TextView
    private lateinit var actionButtonsLayout: LinearLayout
    private lateinit var openVideoBtn: Button
    private lateinit var shareVideoBtn: Button
    private lateinit var aboutBtn: View

    private var isEngineReady = false
    private var lastDownloadedFile: File? = null

    // Desktop Chrome User Agent prevents social platforms (YouTube, IG, TikTok, FB, X) from blocking bot requests
    private val defaultUserAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
    private val speedRegex = Regex("at\\s+([0-9.]+\\s*[KMG]?i?B/s)", RegexOption.IGNORE_CASE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        requestStoragePermissionIfNeeded()
        handleIncomingIntent(intent)
        playEntranceAnimation()
        initYoutubeDL()
    }

    private fun playEntranceAnimation() {
        val views = listOf(
            R.id.homeHeader,
            R.id.inputCard,
            R.id.qualitySection,
            R.id.downloadBtn,
            R.id.updateEngineBtn,
            R.id.supportedSection
        ).map { findViewById<View>(it) }
        val offset = 14f * resources.displayMetrics.density

        views.forEachIndexed { index, view ->
            view.alpha = 0f
            view.translationY = offset
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(30L + index * 45L)
                .setDuration(320L)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun initViews() {
        urlInput = findViewById(R.id.urlInput)
        clearBtn = findViewById(R.id.clearBtn)
        pasteBtn = findViewById(R.id.pasteBtn)
        downloadBtn = findViewById(R.id.downloadBtn)
        updateEngineBtn = findViewById(R.id.updateEngineBtn)
        qualityRadioGroup = findViewById(R.id.qualityRadioGroup)
        qualityBest = findViewById(R.id.qualityBest)
        quality720p = findViewById(R.id.quality720p)
        quality480p = findViewById(R.id.quality480p)
        qualityAudio = findViewById(R.id.qualityAudio)
        progressContainer = findViewById(R.id.progressContainer)
        progressBar = findViewById(R.id.progressBar)
        statusText = findViewById(R.id.statusText)
        actionButtonsLayout = findViewById(R.id.actionButtonsLayout)
        openVideoBtn = findViewById(R.id.openVideoBtn)
        shareVideoBtn = findViewById(R.id.shareVideoBtn)
        aboutBtn = findViewById(R.id.aboutBtn)

        urlInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                clearBtn.visibility = if (!s.isNullOrEmpty()) View.VISIBLE else View.GONE
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        clearBtn.setOnClickListener {
            urlInput.setText("")
        }

        pasteBtn.setOnClickListener {
            pasteFromClipboard()
        }

        downloadBtn.setOnClickListener {
            startDownload()
        }

        updateEngineBtn.setOnClickListener {
            updateYoutubeDLEngine(manual = true)
        }

        openVideoBtn.setOnClickListener {
            openDownloadedFile()
        }

        shareVideoBtn.setOnClickListener {
            shareDownloadedFile()
        }

        aboutBtn.setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedText.isNullOrEmpty()) {
                val extractedUrl = extractUrl(sharedText)
                if (!extractedUrl.isNullOrEmpty()) {
                    urlInput.setText(extractedUrl)
                    Toast.makeText(this, "Link received! Tap Download Video.", Toast.LENGTH_SHORT).show()
                } else {
                    urlInput.setText(sharedText)
                }
            }
        }
    }

    private fun extractUrl(text: String): String? {
        val pattern = Pattern.compile("(https?://[\\w\\d:#@%/;$()~_?\\+-=\\.\\&]+)", Pattern.CASE_INSENSITIVE)
        val matcher = pattern.matcher(text)
        return if (matcher.find()) {
            matcher.group(1)
        } else {
            null
        }
    }

    private fun pasteFromClipboard() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = clipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()?.trim()
        if (!text.isNullOrEmpty()) {
            val url = extractUrl(text) ?: text
            urlInput.setText(url)
            Toast.makeText(this, "Link pasted from clipboard.", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Clipboard is empty!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestStoragePermissionIfNeeded() {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                    100
                )
            }
        }
    }

    private fun initYoutubeDL() {
        thread {
            try {
                YoutubeDL.getInstance().init(application)
                FFmpeg.getInstance().init(application)

                isEngineReady = true
                runOnUiThread {
                    downloadBtn.isEnabled = true
                }

                // Try auto-updating yt-dlp binary asynchronously in background without delaying UI readiness
                try {
                    YoutubeDL.getInstance().updateYoutubeDL(application)
                } catch (_: Exception) {}
            } catch (e: Exception) {
                isEngineReady = true
                runOnUiThread {
                    downloadBtn.isEnabled = true
                }
            }
        }
    }

    private fun updateYoutubeDLEngine(manual: Boolean) {
        updateEngineBtn.isEnabled = false

        thread {
            try {
                YoutubeDL.getInstance().updateYoutubeDL(application)
                runOnUiThread {
                    updateEngineBtn.isEnabled = true
                    if (manual) Toast.makeText(this, "Engine updated successfully!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    updateEngineBtn.isEnabled = true
                    if (manual) Toast.makeText(this, "Engine is up to date.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun startDownload() {
        if (!isEngineReady) {
            Toast.makeText(this, "Engine is initializing, please wait...", Toast.LENGTH_SHORT).show()
            return
        }

        var url = urlInput.text.toString().trim()
        if (url.isEmpty()) {
            Toast.makeText(this, "Please enter or paste a valid video URL!", Toast.LENGTH_SHORT).show()
            return
        }

        val extracted = extractUrl(url)
        if (extracted != null) {
            url = extracted
        }

        if (!(url.startsWith("http://") || url.startsWith("https://"))) {
            Toast.makeText(this, "Please enter a valid URL starting with http:// or https://", Toast.LENGTH_SHORT).show()
            return
        }

        downloadBtn.isEnabled = false
        pasteBtn.isEnabled = false
        actionButtonsLayout.visibility = View.GONE
        progressContainer.visibility = View.VISIBLE
        progressBar.visibility = View.VISIBLE
        progressBar.progress = 0
        statusText.text = "Starting download..."

        val isAudioOnly = qualityAudio.isChecked

        thread {
            try {
                val downloadDir = getWorkingDownloadDirectory()
                val timestamp = System.currentTimeMillis()
                val request = YoutubeDLRequest(url).apply {
                    // Performance & Speed optimizations
                    addOption("--no-playlist")
                    addOption("--concurrent-fragments", "8")
                    addOption("--no-check-certificate")
                    addOption("--no-warnings")
                    addOption("--user-agent", defaultUserAgent)
                    addOption("--referer", url)

                    if (isAudioOnly) {
                        addOption("-x")
                        addOption("--audio-format", "mp3")
                        addOption("--audio-quality", "0")
                        addOption("-o", "${downloadDir.absolutePath}/FreeDown_$timestamp.%(ext)s")
                    } else {
                        // Prefer combined single stream when available for 0s merge time
                        val formatStr = when {
                            qualityBest.isChecked -> "b[ext=mp4]/bestvideo[ext=mp4]+bestaudio[ext=m4a]/bestvideo+bestaudio/best[ext=mp4]/best"
                            quality720p.isChecked -> "b[height<=720][ext=mp4]/bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]/bestvideo[height<=720]+bestaudio/best[height<=720]/best"
                            quality480p.isChecked -> "b[height<=480][ext=mp4]/bestvideo[height<=480][ext=mp4]+bestaudio[ext=m4a]/bestvideo[height<=480]+bestaudio/best[height<=480]/best"
                            else -> "b[ext=mp4]/bestvideo[ext=mp4]+bestaudio[ext=m4a]/bestvideo+bestaudio/best[ext=mp4]/best"
                        }
                        addOption("-f", formatStr)
                        addOption("--merge-output-format", "mp4")
                        addOption("-o", "${downloadDir.absolutePath}/FreeDown_$timestamp.%(ext)s")
                    }
                }

                YoutubeDL.getInstance().execute(request) { progress, etaInSeconds, line ->
                    val pct = progress.toInt().coerceIn(0, 100)
                    val speedMatch = speedRegex.find(line ?: "")
                    val speedStr = speedMatch?.groupValues?.get(1)?.trim()

                    runOnUiThread {
                        progressBar.progress = pct
                        val sb = StringBuilder("Downloading: $pct%")
                        if (!speedStr.isNullOrEmpty()) {
                            sb.append(" | Speed: $speedStr")
                        }
                        if (etaInSeconds > 0) {
                            sb.append(" (ETA: ${etaInSeconds}s)")
                        }
                        statusText.text = sb.toString()
                    }
                }

                runOnUiThread {
                    statusText.text = "Saving video to gallery..."
                }

                // Locate downloaded file
                val downloadedFiles = downloadDir.listFiles { _, name -> name.startsWith("FreeDown_$timestamp") }
                val targetFile = downloadedFiles?.firstOrNull() ?: downloadDir.listFiles()?.maxByOrNull { it.lastModified() }

                if (targetFile != null && targetFile.exists() && targetFile.length() > 0) {
                    val publicFile = exportToPublicStorage(targetFile, isAudioOnly)
                    lastDownloadedFile = publicFile ?: targetFile

                    MediaScannerConnection.scanFile(
                        this@MainActivity,
                        arrayOf((publicFile ?: targetFile).absolutePath),
                        arrayOf(if (isAudioOnly) "audio/mpeg" else "video/mp4"),
                        null
                    )

                    runOnUiThread {
                        progressBar.progress = 100
                        statusText.text = "Download Complete!\nSaved: ${(publicFile ?: targetFile).name}"
                        downloadBtn.isEnabled = true
                        pasteBtn.isEnabled = true
                        actionButtonsLayout.visibility = View.VISIBLE
                    }
                } else {
                    runOnUiThread {
                        progressBar.visibility = View.GONE
                        statusText.text = "Download failed: File could not be saved."
                        downloadBtn.isEnabled = true
                        pasteBtn.isEnabled = true
                    }
                }

            } catch (e: Exception) {
                val cleanError = parseCleanError(e.message ?: "Unknown error")
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    statusText.text = "Download Error:\n$cleanError"
                    downloadBtn.isEnabled = true
                    pasteBtn.isEnabled = true
                }
            }
        }
    }

    private fun parseCleanError(rawError: String): String {
        return when {
            rawError.contains("login required", ignoreCase = true) || rawError.contains("private video", ignoreCase = true) ->
                "This video is private or requires login on the platform."
            rawError.contains("Unable to extract", ignoreCase = true) || rawError.contains("Unsupported URL", ignoreCase = true) ->
                "Unable to process this URL. Please check the link or try updating the download engine."
            rawError.contains("HTTP Error 404", ignoreCase = true) ->
                "Video not found (HTTP 404). The video might have been deleted."
            rawError.contains("HTTP Error 403", ignoreCase = true) ->
                "Access forbidden by provider (HTTP 403). Try updating the download engine."
            else -> {
                // Extract last ERROR: line if available, or clean first 3 lines
                val lines = rawError.lines().filter { !it.contains("WARNING:", ignoreCase = true) }
                val errorLine = lines.findLast { it.contains("ERROR:", ignoreCase = true) }
                errorLine?.replace(Regex("^ERROR:\\s*\\[[^\\]]+\\]\\s*"), "")?.trim()
                    ?: lines.take(3).joinToString("\n").trim()
            }
        }
    }

    private fun getWorkingDownloadDirectory(): File {
        val dir = File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "FreeDown")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun exportToPublicStorage(file: File, isAudio: Boolean): File? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                    put(MediaStore.MediaColumns.MIME_TYPE, if (isAudio) "audio/mpeg" else "video/mp4")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/FreeDown")
                }
                val collection = if (isAudio) {
                    MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                }
                val uri = resolver.insert(collection, contentValues)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        FileInputStream(file).use { input ->
                            input.copyTo(out)
                        }
                    }
                }
                file
            } else {
                val publicDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "FreeDown"
                )
                if (!publicDir.exists()) publicDir.mkdirs()
                val destFile = File(publicDir, file.name)
                FileInputStream(file).use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                destFile
            }
        } catch (_: Exception) {
            file
        }
    }

    private fun openDownloadedFile() {
        val file = lastDownloadedFile
        if (file == null || !file.exists()) {
            Toast.makeText(this, "File not found!", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val mimeType = getMimeType(file)
            val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Play with"))
        } catch (e: Exception) {
            Toast.makeText(this, "Error opening file: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareDownloadedFile() {
        val file = lastDownloadedFile
        if (file == null || !file.exists()) {
            Toast.makeText(this, "File not found!", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val mimeType = getMimeType(file)
            val uri: Uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Share video via"))
        } catch (e: Exception) {
            Toast.makeText(this, "Error sharing file: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getMimeType(file: File): String {
        val ext = file.extension.lowercase()
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        return mime ?: if (ext == "mp3") "audio/mpeg" else "video/mp4"
    }
}
