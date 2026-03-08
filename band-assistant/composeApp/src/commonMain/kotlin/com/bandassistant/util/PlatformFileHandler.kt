package com.bandassistant.util

interface PlatformFileHandler {
    /**
     * Saves a file to a specific location chosen by the user (Desktop) 
     * or shares it via system dialog (Android).
     */
    fun saveFile(fileName: String, content: String, mimeType: String)

    /**
     * Specifically triggers the system share sheet for a file.
     */
    fun shareFile(fileName: String, content: String, mimeType: String)

    /**
     * Shares plain text.
     */
    fun shareText(title: String, content: String)

    /**
     * Sends content to the printer.
     */
    fun printText(title: String, content: String)
    
    fun pickFile(onContentReceived: (String?) -> Unit)

    fun copyToClipboard(text: String)
}
