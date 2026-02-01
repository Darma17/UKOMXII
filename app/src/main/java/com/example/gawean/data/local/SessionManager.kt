package com.example.gawean.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.gawean.data.model.UserData

class SessionManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREF_NAME = "GaweanSession"
        private const val KEY_TOKEN = "token"
        private const val KEY_TOKEN_TYPE = "token_type"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAMA = "user_nama"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_PHONE = "user_phone"
        private const val KEY_USER_PHOTO = "user_photo"
        private const val KEY_USER_ADDRESS = "user_address"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"

        // Local file paths
        private const val KEY_LOCAL_PROFILE_PHOTO_PATH = "local_profile_photo_path"
        private const val KEY_LOCAL_CV_PATH = "local_cv_path"
        private const val KEY_LOCAL_IJAZAH_PATH = "local_ijazah_path"
        private const val KEY_LOCAL_KTP_PATH = "local_ktp_path"
    }

    // Simpan session setelah login berhasil
    fun saveSession(token: String, tokenType: String, user: UserData) {
        prefs.edit().apply {
            putString(KEY_TOKEN, token)
            putString(KEY_TOKEN_TYPE, tokenType)
            putInt(KEY_USER_ID, user.id)
            putString(KEY_USER_NAMA, user.nama)
            putString(KEY_USER_EMAIL, user.email)
            putString(KEY_USER_PHONE, user.nomor_telepon)
            putString(KEY_USER_PHOTO, user.foto_profile)
            putString(KEY_USER_ADDRESS, user.alamat)
            putString(KEY_USER_ROLE, user.role)
            putBoolean(KEY_IS_LOGGED_IN, true)
            apply()
        }
    }

    // Mendapatkan token untuk API request
    fun getToken(): String? {
        return prefs.getString(KEY_TOKEN, null)
    }

    fun getTokenType(): String? {
        return prefs.getString(KEY_TOKEN_TYPE, "Bearer")
    }

    // Mendapatkan full authorization header
    fun getAuthHeader(): String {
        val tokenType = getTokenType() ?: "Bearer"
        val token = getToken() ?: ""
        return "$tokenType $token"
    }

    // Cek apakah user sudah login
    fun isLoggedIn(): Boolean {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    // Mendapatkan data user
    fun getUserId(): Int = prefs.getInt(KEY_USER_ID, 0)
    fun getUserNama(): String? = prefs.getString(KEY_USER_NAMA, null)
    fun getUserEmail(): String? = prefs.getString(KEY_USER_EMAIL, null)
    fun getUserPhone(): String? = prefs.getString(KEY_USER_PHONE, null)
    fun getUserPhoto(): String? = prefs.getString(KEY_USER_PHOTO, null)
    fun getUserAddress(): String? = prefs.getString(KEY_USER_ADDRESS, null)
    fun getUserRole(): String? = prefs.getString(KEY_USER_ROLE, null)

    // ========== Local File Paths ==========

    /**
     * Simpan path file foto profile lokal
     */
    fun saveLocalProfilePhotoPath(path: String?) {
        prefs.edit().putString(KEY_LOCAL_PROFILE_PHOTO_PATH, path).apply()
    }

    /**
     * Ambil path file foto profile lokal
     */
    fun getLocalProfilePhotoPath(): String? = prefs.getString(KEY_LOCAL_PROFILE_PHOTO_PATH, null)

    /**
     * Simpan path file CV lokal
     */
    fun saveLocalCVPath(path: String?) {
        prefs.edit().putString(KEY_LOCAL_CV_PATH, path).apply()
    }

    /**
     * Ambil path file CV lokal
     */
    fun getLocalCVPath(): String? = prefs.getString(KEY_LOCAL_CV_PATH, null)

    /**
     * Simpan path file Ijazah lokal
     */
    fun saveLocalIjazahPath(path: String?) {
        prefs.edit().putString(KEY_LOCAL_IJAZAH_PATH, path).apply()
    }

    /**
     * Ambil path file Ijazah lokal
     */
    fun getLocalIjazahPath(): String? = prefs.getString(KEY_LOCAL_IJAZAH_PATH, null)

    /**
     * Simpan path file KTP lokal
     */
    fun saveLocalKTPPath(path: String?) {
        prefs.edit().putString(KEY_LOCAL_KTP_PATH, path).apply()
    }

    /**
     * Ambil path file KTP lokal
     */
    fun getLocalKTPPath(): String? = prefs.getString(KEY_LOCAL_KTP_PATH, null)

    /**
     * Update nama pengguna
     */
    fun updateUserNama(nama: String) {
        prefs.edit().putString(KEY_USER_NAMA, nama).apply()
    }

    /**
     * Update nomor telepon
     */
    fun updateUserPhone(phone: String?) {
        prefs.edit().putString(KEY_USER_PHONE, phone).apply()
    }

    /**
     * Update alamat
     */
    fun updateUserAddress(address: String?) {
        prefs.edit().putString(KEY_USER_ADDRESS, address).apply()
    }

    /**
     * Update foto profile URL dari API
     */
    fun updateUserPhoto(photoUrl: String?) {
        prefs.edit().putString(KEY_USER_PHOTO, photoUrl).apply()
    }

    /**
     * Hapus semua path file lokal (untuk logout)
     */
    fun clearLocalFilePaths() {
        prefs.edit().apply {
            remove(KEY_LOCAL_PROFILE_PHOTO_PATH)
            remove(KEY_LOCAL_CV_PATH)
            remove(KEY_LOCAL_IJAZAH_PATH)
            remove(KEY_LOCAL_KTP_PATH)
            apply()
        }
    }

    // Logout - hapus semua session
    fun clearSession() {
        prefs.edit().clear().apply()
    }
}

