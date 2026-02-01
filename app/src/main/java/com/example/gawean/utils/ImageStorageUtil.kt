package com.example.gawean.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Utility class untuk menyimpan dan mengelola gambar di internal storage
 */
object ImageStorageUtil {

    private const val TAG = "ImageStorageUtil"
    private const val PROFILE_IMAGE_DIR = "profile_images"
    private const val PROFILE_IMAGE_NAME = "profile_photo.jpg"
    private const val COMPRESSION_QUALITY = 90

    /**
     * Menyimpan gambar dari Uri ke internal storage
     * @param context Context aplikasi
     * @param uri Uri gambar yang dipilih user
     * @param fileName Nama file (opsional, default: profile_photo.jpg)
     * @return Path absolut file yang disimpan, atau null jika gagal
     */
    fun saveImageFromUri(
        context: Context,
        uri: Uri,
        fileName: String = PROFILE_IMAGE_NAME
    ): String? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            inputStream?.use { stream ->
                val bitmap = BitmapFactory.decodeStream(stream)
                saveBitmapToInternalStorage(context, bitmap, fileName)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saving image from Uri: ${e.message}", e)
            null
        }
    }

    /**
     * Menyimpan Bitmap ke internal storage
     * @param context Context aplikasi
     * @param bitmap Bitmap yang akan disimpan
     * @param fileName Nama file
     * @return Path absolut file yang disimpan, atau null jika gagal
     */
    fun saveBitmapToInternalStorage(
        context: Context,
        bitmap: Bitmap,
        fileName: String = PROFILE_IMAGE_NAME
    ): String? {
        return try {
            // Buat direktori jika belum ada
            val directory = File(context.filesDir, PROFILE_IMAGE_DIR)
            if (!directory.exists()) {
                directory.mkdirs()
            }

            // Buat file baru
            val file = File(directory, fileName)

            // Simpan bitmap ke file
            FileOutputStream(file).use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, COMPRESSION_QUALITY, outputStream)
                outputStream.flush()
            }

            Log.d(TAG, "Image saved successfully: ${file.absolutePath}")
            file.absolutePath
        } catch (e: IOException) {
            Log.e(TAG, "Error saving bitmap: ${e.message}", e)
            null
        }
    }

    /**
     * Download gambar dari URL dan simpan ke internal storage
     * @param context Context aplikasi
     * @param imageUrl URL gambar
     * @param fileName Nama file
     * @return Path absolut file yang disimpan, atau null jika gagal
     */
    suspend fun downloadAndSaveImage(
        context: Context,
        imageUrl: String,
        fileName: String = PROFILE_IMAGE_NAME
    ): String? = withContext(Dispatchers.IO) {
        try {
            val url = URL(imageUrl)
            val connection = url.openConnection() as HttpURLConnection
            connection.doInput = true
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.connect()

            val inputStream = connection.inputStream
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            connection.disconnect()

            bitmap?.let {
                saveBitmapToInternalStorage(context, it, fileName)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error downloading image: ${e.message}", e)
            null
        }
    }

    /**
     * Load Bitmap dari path file lokal
     * @param filePath Path absolut file
     * @return Bitmap atau null jika gagal
     */
    fun loadBitmapFromPath(filePath: String): Bitmap? {
        return try {
            val file = File(filePath)
            if (file.exists()) {
                BitmapFactory.decodeFile(filePath)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading bitmap: ${e.message}", e)
            null
        }
    }

    /**
     * Cek apakah file ada di path yang diberikan
     * @param filePath Path absolut file
     * @return true jika file ada
     */
    fun fileExists(filePath: String?): Boolean {
        if (filePath.isNullOrEmpty()) return false
        return File(filePath).exists()
    }

    /**
     * Hapus file gambar dari internal storage
     * @param filePath Path absolut file
     * @return true jika berhasil dihapus
     */
    fun deleteImage(filePath: String): Boolean {
        return try {
            val file = File(filePath)
            if (file.exists()) {
                file.delete()
            } else {
                true // File sudah tidak ada
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting image: ${e.message}", e)
            false
        }
    }

    /**
     * Mendapatkan File dari path internal storage untuk keperluan upload
     * @param context Context aplikasi
     * @param fileName Nama file
     * @return File atau null
     */
    fun getImageFile(context: Context, fileName: String = PROFILE_IMAGE_NAME): File? {
        val directory = File(context.filesDir, PROFILE_IMAGE_DIR)
        val file = File(directory, fileName)
        return if (file.exists()) file else null
    }

    /**
     * Generate unique filename untuk menyimpan multiple files
     * @param prefix Prefix nama file (contoh: "sertifikat")
     * @param extension Extension file (contoh: "jpg")
     * @return Nama file unik
     */
    fun generateUniqueFileName(prefix: String, extension: String = "jpg"): String {
        return "${prefix}_${UUID.randomUUID()}.$extension"
    }

    /**
     * Mendapatkan path direktori untuk profile images
     */
    fun getProfileImageDirectory(context: Context): File {
        val directory = File(context.filesDir, PROFILE_IMAGE_DIR)
        if (!directory.exists()) {
            directory.mkdirs()
        }
        return directory
    }

    /**
     * Hapus semua gambar profile dari internal storage
     */
    fun clearAllProfileImages(context: Context): Boolean {
        return try {
            val directory = File(context.filesDir, PROFILE_IMAGE_DIR)
            if (directory.exists()) {
                directory.listFiles()?.forEach { it.delete() }
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing profile images: ${e.message}", e)
            false
        }
    }
}

