package com.bandassistant.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

class AndroidFileHandler(private val context: Context) : PlatformFileHandler {

    override fun saveFile(fileName: String, content: String, mimeType: String) {
        // For Android, "Saving" usually means sharing to a File Manager or Downloads
        shareFile(fileName, content, mimeType)
    }

    override fun shareFile(fileName: String, content: String, mimeType: String) {
        val file = File(context.cacheDir, fileName)
        file.writeText(content)
        
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        
        val chooser = Intent.createChooser(intent, "Share Report")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    override fun shareText(title: String, content: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        val chooser = Intent.createChooser(intent, title)
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    override fun printText(title: String, content: String) {
        // Use HTML sharing for print on Android, or a dedicated print service
        // For simplicity in MVP, we share the HTML file which Android can print
        shareFile("$title.html", content, "text/html")
    }

    override fun pickFile(onContentReceived: (String?) -> Unit) {
        // Implement via ActivityResultLauncher in MainActivity
    }

    override fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Band Assistant", text)
        clipboard.setPrimaryClip(clip)
    }
}
