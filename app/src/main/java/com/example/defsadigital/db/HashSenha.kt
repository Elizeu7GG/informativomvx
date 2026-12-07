package com.example.defsadigital.db

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Hash de senha sem dependencias externas.
 *
 * Esquema: HMAC-SHA256 iterado (padrao PBKDF-like) com salt aleatorio de 16 bytes.
 * O formato armazenado e `iteracoes:salt(hex):hash(hex)`.
 *
 * Puramente JVM (sem android.util) para poder ser testado em unidade.
 * Premissa registrada em PLANO_E_ESTADO.md secao 2.4.
 */
object HashSenha {

    private const val ITERACOES = 10_000
    private const val TAMANHO_SALT = 16
    private const val ALGORITMO = "HmacSHA256"

    /** Gera o valor armazenavel para `senha` com salt novo. */
    fun gerar(senha: String): String {
        val salt = ByteArray(TAMANHO_SALT).also { SecureRandom().nextBytes(it) }
        val hash = derivar(senha, salt, ITERACOES)
        return "$ITERACOES:${hex(salt)}:${hex(hash)}"
    }

    /** Compara a senha digitada com o valor armazenado em tempo constante. */
    fun confere(senha: String, armazenado: String): Boolean {
        val partes = armazenado.split(":")
        if (partes.size != 3) return false
        val iteracoes = partes[0].toIntOrNull() ?: return false
        if (iteracoes < 1) return false
        val salt = unhex(partes[1]) ?: return false
        val esperado = unhex(partes[2]) ?: return false
        val obtido = derivar(senha, salt, iteracoes)
        return MessageDigest.isEqual(esperado, obtido)
    }

    private fun derivar(senha: String, salt: ByteArray, iteracoes: Int): ByteArray {
        val mac = Mac.getInstance(ALGORITMO)
        val chave = SecretKeySpec(salt, ALGORITMO)
        mac.init(chave)
        var atual = mac.doFinal(senha.toByteArray(Charsets.UTF_8))
        repeat(iteracoes - 1) {
            mac.init(chave)
            atual = mac.doFinal(atual)
        }
        return atual
    }

    private val HEX = "0123456789abcdef".toCharArray()

    private fun hex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append(HEX[v ushr 4]).append(HEX[v and 0x0F])
        }
        return sb.toString()
    }

    private fun unhex(texto: String): ByteArray? {
        if (texto.length % 2 != 0 || texto.isEmpty()) return null
        val bytes = ByteArray(texto.length / 2)
        for (i in bytes.indices) {
            val hi = Character.digit(texto[i * 2], 16)
            val lo = Character.digit(texto[i * 2 + 1], 16)
            if (hi < 0 || lo < 0) return null
            bytes[i] = ((hi shl 4) or lo).toByte()
        }
        return bytes
    }
}