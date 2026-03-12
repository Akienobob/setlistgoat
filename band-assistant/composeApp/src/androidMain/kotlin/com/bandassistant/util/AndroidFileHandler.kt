package com.bandassistant.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

class AndroidFileHandler(private val context: Context) : PlatformFileHandler {

    private var currentPickCallback: ((String?) -> Unit)? = null
    
    // Этот лямбда-вызов будет установлен в MainActivity
    var pickerTrigger: (() -> Unit)? = null

    /**
     * Вызывается из MainActivity, когда файл выбран и его содержимое прочитано.
     */
    fun onFilePicked(content: String?) {
        currentPickCallback?.invoke(content)
        currentPickCallback = null
    }

    override fun saveFile(fileName: String, content: String, mimeType: String) {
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
        
        val chooser = Intent.createChooser(intent, "Share File")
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
        shareFile("$title.html", content, "text/html")
    }

    override fun pickFile(onContentReceived: (String?) -> Unit) {
        currentPickCallback = onContentReceived
        pickerTrigger?.invoke() ?: run {
            onContentReceived(null)
        }
    }

    override fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Band Assistant", text)
        clipboard.setPrimaryClip(clip)
    }
}
