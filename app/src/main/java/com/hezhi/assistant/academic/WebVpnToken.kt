package com.hezhi.assistant.academic

import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * 网瑞达（WRD / EnLink）WebVPN 的目标主机令牌。
 *
 * 学校网关的地址形如：
 *   https://<vpn>/https/webvpn<token>/<original-path>
 * 其中 token = AES-128-CBC(host, key, iv) 的十六进制密文，key/iv 相同。
 * 这是学校 WebVPN 前端 bundle 中的固定实现；host 不含端口（端口由网关线路配置）。
 * 用本机常量计算，避免硬编码某个学校的令牌；网关升级若更换算法，需要同步更新。
 */
object WebVpnToken {
    private const val SECRET = "CASB2021EnLink!!"

    fun forHost(host: String): String {
        val key = SECRET.toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(key, "AES"),
            IvParameterSpec(key),
        )
        val encrypted = cipher.doFinal(host.toByteArray(Charsets.UTF_8))
        return encrypted.joinToString("") { "%02x".format(it) }
    }
}

/** 校内教务域名与 WebVPN 包装地址之间的转换（本机只解析，不发起请求）。 */
object WebVpnUrls {
    fun proxyIfInternal(url: String): String? {
        if (url.startsWith(AcademicDefaults.WEBVPN_ORIGIN)) return null
        val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (host != AcademicDefaults.SERVICE_HOST) return null
        val authority = if (uri.port != -1) {
            "${uri.host}:${uri.port}"
        } else {
            AcademicDefaults.SERVICE_AUTHORITY
        }
        val path = uri.rawPath?.ifBlank { "/" } ?: "/"
        val query = uri.rawQuery?.let { "?$it" }.orEmpty()
        val fragment = uri.rawFragment?.let { "#$it" }.orEmpty()
        return "${AcademicDefaults.WEBVPN_ORIGIN}/https/webvpn${WebVpnToken.forHost(authority)}$path$query$fragment"
    }
}
