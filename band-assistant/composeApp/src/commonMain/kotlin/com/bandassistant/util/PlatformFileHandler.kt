package com.bandassistant.util

interface PlatformFileHandler {
    /**
     * Saves a file to the device's storage.
     * @param fileName The suggested name of the file.
     * @param content The string content to save (e.g., JSON).
     * @param mimeType The MIME type (e.g., "application/json").
     */
    fun saveFile(fileName: String, content: String, mimeType: String)

    /**
     * Shares text content using system sharing dialog.
     * @param title The title of the sharing dialog.
     * @param content The text to share.
     */
    fun shareText(title: String, content: String)

    /**
     * Prints the provided text or opens it in a print-friendly format.
     */
    fun printText(title: String, content: String)
    
    /**
     * Opens a file picker to import data.
     * @param onContentReceived Callback with the content of the selected file.
     */
    fun pickFile(onContentReceived: (String?) -> Unit)
}
