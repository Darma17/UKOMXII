package com.example.gawean.utils

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream

/**
 * Utility class untuk membantu proses upload file ke API
 */
object FileUploadUtil {

    /**
     * Membuat RequestBody dari String untuk parameter text
     */
    fun createTextRequestBody(text: String): RequestBody {
        return text.toRequestBody("text/plain".toMediaTypeOrNull())
    }

    /**
     * Membuat MultipartBody.Part dari Uri untuk upload file
     * @param context Context aplikasi
     * @param uri Uri file yang akan diupload
     * @param paramName Nama parameter untuk API (contoh: "foto_profile")
     * @return MultipartBody.Part atau null jika gagal
     */
    fun createMultipartFromUri(
        context: Context,
        uri: Uri,
        paramName: String
    ): MultipartBody.Part? {
        return try {
            val file = uriToFile(context, uri)
            file?.let {
                val mimeType = getMimeType(context, uri) ?: "application/octet-stream"
                val requestBody = it.asRequestBody(mimeType.toMediaTypeOrNull())
                MultipartBody.Part.createFormData(paramName, it.name, requestBody)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Membuat MultipartBody.Part dari File
     */
    fun createMultipartFromFile(
        file: File,
        paramName: String,
        mimeType: String = "image/jpeg"
    ): MultipartBody.Part {
        val requestBody = file.asRequestBody(mimeType.toMediaTypeOrNull())
        return MultipartBody.Part.createFormData(paramName, file.name, requestBody)
    }

    /**
     * Konversi Uri ke File (copy ke cache directory)
     */
    private fun uriToFile(context: Context, uri: Uri): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val fileName = getFileName(context, uri) ?: "temp_file"
            val tempFile = File(context.cacheDir, fileName)

            FileOutputStream(tempFile).use { outputStream ->
                inputStream.copyTo(outputStream)
            }
            inputStream.close()

            tempFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Mendapatkan nama file dari Uri
     */
    fun getFileName(context: Context, uri: Uri): String? {
        var fileName: String? = null

        when (uri.scheme) {
            "content" -> {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIndex >= 0) {
                            fileName = cursor.getString(nameIndex)
                        }
                    }
                }
            }
            "file" -> {
                fileName = uri.lastPathSegment
            }
        }

        return fileName
    }

    /**
     * Mendapatkan MIME type dari Uri
     */
    fun getMimeType(context: Context, uri: Uri): String? {
        return when (uri.scheme) {
            "content" -> context.contentResolver.getType(uri)
            "file" -> {
                val extension = MimeTypeMap.getFileExtensionFromUrl(uri.toString())
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
            }
            else -> null
        }
    }

    /**
     * Cek apakah Uri adalah gambar
     */
    fun isImage(context: Context, uri: Uri): Boolean {
        val mimeType = getMimeType(context, uri)
        return mimeType?.startsWith("image/") == true
    }

    /**
     * Cek apakah Uri adalah PDF
     */
    fun isPdf(context: Context, uri: Uri): Boolean {
        val mimeType = getMimeType(context, uri)
        return mimeType == "application/pdf"
    }

    /**
     * Mendapatkan ukuran file dari Uri dalam bytes
     */
    fun getFileSize(context: Context, uri: Uri): Long {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex >= 0) {
                        return cursor.getLong(sizeIndex)
                    }
                }
            }
            0L
        } catch (e: Exception) {
            0L
        }
    }

    /**
     * Validasi ukuran file (dalam MB)
     */
    fun validateFileSize(context: Context, uri: Uri, maxSizeMB: Int): Boolean {
        val fileSizeBytes = getFileSize(context, uri)
        val maxSizeBytes = maxSizeMB * 1024 * 1024
        return fileSizeBytes <= maxSizeBytes
    }
}

