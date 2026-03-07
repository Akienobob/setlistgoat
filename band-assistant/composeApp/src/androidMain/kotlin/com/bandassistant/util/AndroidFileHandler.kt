package com.bandassistant.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

class AndroidFileHandler(private val context: Context) : PlatformFileHandler {

    override fun saveFile(fileName: String, content: String, mimeType: String) {
        // На Android для сохранения бэкапа лучше использовать системный диалог создания документа
        // Но для простоты "Поделиться" мы можем создать временный файл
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
        
        val chooser = Intent.createChooser(intent, "Save/Send Backup")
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
        // Упрощенная печать через Share (Android Print Service подхватит)
        shareText("Print: $title", content)
    }

    override fun pickFile(onContentReceived: (String?) -> Unit) {
        // Импорт требует регистрации ActivityResultLauncher, 
        // поэтому полноценная реализация будет в MainActivity или через фрагмент.
        // Пока оставим заглушку для MVP.
    }
}
