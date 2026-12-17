package com.nata.mydownloader

import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var etUrl: EditText
    private lateinit var rbAudio: RadioButton
    private lateinit var btnDownload: Button
    private lateinit var btnFallback: Button
    private lateinit var btnUpdate: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var tvStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etUrl = findViewById(R.id.etUrl)
        rbAudio = findViewById(R.id.rbAudio)
        btnDownload = findViewById(R.id.btnDownload)
        btnFallback = findViewById(R.id.btnFallback)
        btnUpdate = findViewById(R.id.btnUpdate)
        progressBar = findViewById(R.id.progressBar)
        tvStatus = findViewById(R.id.tvStatus)

        try {
            YoutubeDL.getInstance().init(this)
            FFmpeg.getInstance().init(this)
        } catch (e: Exception) {
            tvStatus.text = "Gagal init: ${e.message}"
        }

        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.let {
                etUrl.setText(it.trim())
            }
        }

        btnDownload.setOnClickListener {
            val url = etUrl.text.toString().trim()
            if (url.isEmpty()) {
                Toast.makeText(this, "Paste link dulu!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            btnFallback.visibility = View.GONE
            startDownload(url, rbAudio.isChecked)
        }

        btnFallback.setOnClickListener {
            val url = etUrl.text.toString().trim()
            if (url.isNotEmpty()) {
                openFallback(url)
            }
        }

        btnUpdate.setOnClickListener {
            updateYtDlp()
        }
    }

    private fun openFallback(url: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
        }
        startActivity(Intent.createChooser(shareIntent, "Kirim link ke Mori / App lain"))
    }

    private fun startDownload(url: String, audioOnly: Boolean) {
        btnDownload.isEnabled = false
        progressBar.progress = 0
        tvStatus.text = "Memulai download..."

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val downloadDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "Downloader"
                )
                if (!downloadDir.exists()) downloadDir.mkdirs()

                val request = YoutubeDLRequest(url)
                request.addOption("-o", "${downloadDir.absolutePath}/%(title)s.%(ext)s")
                request.addOption("--no-mtime")

                if (audioOnly) {
                    request.addOption("-x")
                    request.addOption("--audio-format", "mp3")
                } else {
                    request.addOption("-f", "bestvideo[ext=mp4]+bestaudio[ext=m4a]/best[ext=mp4]/best")
                    request.addOption("--merge-output-format", "mp4")
                }

                YoutubeDL.getInstance().execute(request) { progress, _, line ->
                    runOnUiThread {
                        progressBar.progress = progress.toInt()
                        tvStatus.text = line
                    }
                }

                withContext(Dispatchers.Main) {
                    tvStatus.text = "Selesai! Tersimpan di folder Download/Downloader"
                    progressBar.progress = 100
                    btnDownload.isEnabled = true
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    tvStatus.text = "Error: ${e.message}\n\nKalau gagal, pencet tombol Fallback di atas."
                    btnFallback.visibility = View.VISIBLE
                    btnDownload.isEnabled = true
                }
            }
        }
    }

    private fun updateYtDlp() {
        btnUpdate.isEnabled = false
        tvStatus.text = "Mengecek update yt-dlp..."
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val status = YoutubeDL.getInstance().updateYoutubeDL(this@MainActivity)
                withContext(Dispatchers.Main) {
                    tvStatus.text = "Update status: $status"
                    btnUpdate.isEnabled = true
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    tvStatus.text = "Gagal update: ${e.message}"
                    btnUpdate.isEnabled = true
                }
            }
        }
    }
}
