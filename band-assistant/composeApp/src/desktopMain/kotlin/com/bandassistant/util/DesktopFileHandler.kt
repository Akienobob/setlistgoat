package com.bandassistant.util

import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

class DesktopFileHandler(private val frame: Frame? = null) : PlatformFileHandler {

    override fun saveFile(fileName: String, content: String, mimeType: String) {
        val fileDialog = FileDialog(frame, "Save Backup", FileDialog.SAVE)
        fileDialog.file = fileName
        fileDialog.isVisible = true
        
        val selectedFile = fileDialog.file
        val selectedDirectory = fileDialog.directory
        
        if (selectedFile != null && selectedDirectory != null) {
            File(selectedDirectory, selectedFile).writeText(content)
        }
    }

    override fun shareText(title: String, content: String) {
        // Копируем в буфер обмена для удобства вставки в мессенджеры
        val selection = StringSelection(content)
        Toolkit.getDefaultToolkit().systemClipboard.setContents(selection, selection)
        
        // Также открываем временный файл, чтобы пользователь мог видеть, что он копирует
        val tempFile = File.createTempFile("share_", ".txt")
        tempFile.writeText(content)
        Desktop.getDesktop().open(tempFile)
    }

    override fun printText(title: String, content: String) {
        val tempFile = File.createTempFile("print_", ".txt")
        tempFile.writeText(content)
        Desktop.getDesktop().print(tempFile)
    }

    override fun pickFile(onContentReceived: (String?) -> Unit) {
        val fileDialog = FileDialog(frame, "Import Data", FileDialog.LOAD)
        fileDialog.isVisible = true
        
        val selectedFile = fileDialog.file
        val selectedDirectory = fileDialog.directory
        
        if (selectedFile != null && selectedDirectory != null) {
            onContentReceived(File(selectedDirectory, selectedFile).readText())
        } else {
            onContentReceived(null)
        }
    }
}
