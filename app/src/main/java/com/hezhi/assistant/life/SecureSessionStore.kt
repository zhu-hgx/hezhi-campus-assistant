package com.hezhi.assistant.life

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * 生活服务模块的私有会话存储。
 *
 * 只保存登录 Token、学号/手机号等会话信息，不保存密码或短信验证码。
 * 与快递平台凭据一样使用 Android Keystore 主密钥加密后落盘。
 */
class SecureSessionStore(context: Context, fileName: String) {
    private val prefs = EncryptedSharedPreferencesFactory.create(context, fileName)

    fun get(key: String): String? = runCatching {
        prefs.getString(key, null)?.takeIf { it.isNotBlank() }
    }.getOrNull()

    fun put(key: String, value: String?) {
        val editor = prefs.edit()
        if (value.isNullOrBlank()) editor.remove(key) else editor.putString(key, value)
        editor.apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}

private object EncryptedSharedPreferencesFactory {
    fun create(context: Context, fileName: String) = EncryptedSharedPreferences.create(
        context.applicationContext,
        fileName,
        MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )
}
