package com.bandassistant.util

import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

class DesktopFileHandler(private val frame: Frame? = null) : PlatformFileHandler {

    override fun saveFile(fileName: String, content: String, mimeType: String) {
        val fileDialog = FileDialog(frame, "Save File", FileDialog.SAVE)
        fileDialog.file = fileName
        fileDialog.isVisible = true
        
        val selectedFile = fileDialog.file
        val selectedDirectory = fileDialog.directory
        
        if (selectedFile != null && selectedDirectory != null) {
            File(selectedDirectory, selectedFile).writeText(content)
        }
    }

    override fun shareFile(fileName: String, content: String, mimeType: String) {
        // On desktop, "sharing" a file is best done by saving to tmp and showing in explorer
        val tempDir = File(System.getProperty("java.io.tmpdir"), "BandAssistant")
        if (!tempDir.exists()) tempDir.mkdirs()
        
        val tempFile = File(tempDir, fileName)
        tempFile.writeText(content)
        
        val os = System.getProperty("os.name").lowercase()
        try {
            if (os.contains("win")) {
                // Windows: Open explorer and select the file
                Runtime.getRuntime().exec("explorer.exe /select,\"${tempFile.absolutePath}\"")
            } else if (os.contains("mac")) {
                // macOS: Open Finder and select the file
                Runtime.getRuntime().exec(arrayOf("open", "-R", tempFile.absolutePath))
            } else {
                // Linux / Others: Just open the folder
                Desktop.getDesktop().browse(tempFile.parentFile.toURI())
            }
        } catch (e: Exception) {
            Desktop.getDesktop().browse(tempFile.parentFile.toURI())
        }
    }

    override fun shareText(title: String, content: String) {
        copyToClipboard(content)
        val tempFile = File.createTempFile("share_", ".txt")
        tempFile.writeText(content)
        Desktop.getDesktop().open(tempFile)
    }

    override fun printText(title: String, content: String) {
        val htmlContent = if (content.trim().startsWith("<!DOCTYPE html>")) {
            content.replace("</body>", "<script>window.print();</script></body>")
        } else {
            "<html><body><pre>$content</pre><script>window.print();</script></body></html>"
        }
        
        val tempFile = File.createTempFile("print_", ".html")
        tempFile.writeText(htmlContent)
        Desktop.getDesktop().browse(tempFile.toURI())
    }

    override fun pickFile(onContentReceived: (String?) -> Unit) {
        val fileDialog = FileDialog(frame, "Open File", FileDialog.LOAD)
        fileDialog.isVisible = true
        
        val selectedFile = fileDialog.file
        val selectedDirectory = fileDialog.directory
        
        if (selectedFile != null && selectedDirectory != null) {
            onContentReceived(File(selectedDirectory, selectedFile).readText())
        } else {
            onContentReceived(null)
        }
    }

    override fun copyToClipboard(text: String) {
        val selection = StringSelection(text)
        Toolkit.getDefaultToolkit().systemClipboard.setContents(selection, selection)
    }
}
