package com.vaultx.app.core.security

import java.nio.CharBuffer
import java.text.Normalizer

/**
 * Unicode policy (ADR 11): the Master Password is NFC-normalized and UTF-8 encoded. Nothing else
 * is changed: no trimming, no case folding. The same function is used at creation and unlock.
 */
object PasswordCodec {
    fun normalized(chars: CharArray): String = Normalizer.normalize(CharBuffer.wrap(chars), Normalizer.Form.NFC)
    fun normalized(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC)
    fun toBytes(chars: CharArray): ByteArray = normalized(chars).toByteArray(Charsets.UTF_8)
}
