package com.hezhi.assistant.life.yunsport

import org.bouncycastle.crypto.engines.SM4Engine
import org.bouncycastle.crypto.paddings.PKCS7Padding
import org.bouncycastle.crypto.paddings.PaddedBufferedBlockCipher
import org.bouncycastle.crypto.params.KeyParameter
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64

/**
 * 云运动 3.6.x 客户端协议常量与签名。
 *
 * 这是社区对学校自建/平台托管服务的逆向结果，不是官方 SDK；本应用只使用其中的
 * 查询接口（目标、记录、成绩），不发送 start/split/finish。
 */
object YunSportProtocol {
    const val BASE_URL = "https://sports.aiyyd.com:8000/"
    const val SCHOOL_ID = "122" // 合肥职业技术学院，来自公共学校目录
    const val VERSION = "3.6.6"
    const val APP_SECRET = "0h1UIfMDSc7piesRINRXXfkE"
    const val PLATFORM = "ios"
    const val SYS_VERSION = "26.6"
    const val DEVICE_NAME = "iPhone 16 Pro"
    const val USER_AGENT = "LePao/3.6.6 (iPhone; iOS 26.6; Scale/3.00)"
    const val SM4_KEY_B64 = "JXhWGZjmhhXN+nt8nLpNxA=="
    const val CIPHER_KEY =
        "BGfbsG9EkXz5KeCva8E0MisBeS6bhBEDId3VXeIuBoiBMZU0Mosv7PqKsvqxZ3PjkUlsjzh09Se629SWW45XP4TIUeXoLpYzgk5fAMbg0VNVnXuLH9xVzdHAeM+1qJrgvwwkwio85/DnrP1aArvVQrw3N4xd5tugqQ=="

    fun md5Sign(utc: String, uuid: String): String {
        val raw = "platform=$PLATFORM&utc=$utc&uuid=$uuid&appsecret=$APP_SECRET"
        val bytes = MessageDigest.getInstance("MD5").digest(raw.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
    }
}

object YunSportCrypto {
    private val sm4Key: ByteArray = Base64.getDecoder().decode(YunSportProtocol.SM4_KEY_B64)

    fun encrypt(plain: ByteArray): ByteArray = sm4(true, plain)
    fun decrypt(cipher: ByteArray): ByteArray = sm4(false, cipher)

    fun decryptEnvelopeContent(encoded: String): ByteArray {
        val cipher = Base64.getDecoder().decode(encoded)
        val plain = decrypt(cipher)
        return if (isGzip(plain)) gunzip(plain) else plain
    }

    fun gzip(bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(bytes) }
        return out.toByteArray()
    }

    fun gunzip(bytes: ByteArray): ByteArray {
        GZIPInputStream(ByteArrayInputStream(bytes)).use { input ->
            val out = ByteArrayOutputStream()
            input.copyTo(out)
            return out.toByteArray()
        }
    }

    fun isGzip(bytes: ByteArray): Boolean =
        bytes.size >= 2 && bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte()

    private fun sm4(encrypt: Boolean, input: ByteArray): ByteArray {
        val cipher = PaddedBufferedBlockCipher(SM4Engine(), PKCS7Padding())
        cipher.init(encrypt, KeyParameter(sm4Key))
        val out = ByteArray(cipher.getOutputSize(input.size))
        var length = cipher.processBytes(input, 0, input.size, out, 0)
        length += cipher.doFinal(out, length)
        return out.copyOf(length)
    }
}
