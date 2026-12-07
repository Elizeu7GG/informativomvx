package com.example.defsadigital.db

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Testes do hash de senha (JVM pura, sem Android). */
class HashSenhaTest {

    @Test
    fun `confere aceita a senha correta`() {
        val armazenado = HashSenha.gerar("admin")
        assertTrue(HashSenha.confere("admin", armazenado))
    }

    @Test
    fun `confere rejeita senha errada`() {
        val armazenado = HashSenha.gerar("admin")
        assertFalse(HashSenha.confere("Admin", armazenado))
        assertFalse(HashSenha.confere("admin1", armazenado))
        assertFalse(HashSenha.confere("", armazenado))
    }

    @Test
    fun `mesma senha gera hashes diferentes (salt aleatorio)`() {
        val um = HashSenha.gerar("teste123")
        val dois = HashSenha.gerar("teste123")
        assertNotEquals(um, dois)
        assertTrue(HashSenha.confere("teste123", um))
        assertTrue(HashSenha.confere("teste123", dois))
    }

    @Test
    fun `valor armazenado nao contem a senha em texto simples`() {
        val armazenado = HashSenha.gerar("segredomvx")
        assertFalse(armazenado.contains("segredomvx"))
    }

    @Test
    fun `formato invalido e rejeitado`() {
        assertFalse(HashSenha.confere("x", ""))
        assertFalse(HashSenha.confere("x", "lixo"))
        assertFalse(HashSenha.confere("x", "0:abc"))
        assertFalse(HashSenha.confere("x", "0:zz:zz"))
        assertFalse(HashSenha.confere("x", "-1:00:00"))
    }

    @Test
    fun `formato eh iteracoes colon salt colon hash`() {
        val armazenado = HashSenha.gerar("admin")
        val partes = armazenado.split(":")
        assertTrue(partes.size == 3)
        assertTrue(partes[0].toInt() >= 1)
        assertTrue(partes[1].length == 32) // 16 bytes em hex
        assertTrue(partes[2].isNotEmpty())
    }
}