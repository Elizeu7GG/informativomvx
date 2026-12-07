package com.example.defsadigital.trilha

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CpfTest {

    @Test
    fun `aceita CPF valido com e sem mascara`() {
        assertTrue(Cpf.valido("52998224725"))
        assertTrue(Cpf.valido("529.982.247-25"))
        assertTrue(Cpf.valido(" 529 982 247 25 "))
    }

    @Test
    fun `rejeita CPF com digitos verificadores errados`() {
        assertFalse(Cpf.valido("52998224724"))
        assertFalse(Cpf.valido("529.982.247-26"))
        assertFalse(Cpf.valido("12345678900"))
    }

    @Test
    fun `rejeita sequencias repetidas e tamanhos invalidos`() {
        assertFalse(Cpf.valido("00000000000"))
        assertFalse(Cpf.valido("111.111.111-11"))
        assertFalse(Cpf.valido("99999999999"))
        assertFalse(Cpf.valido("5299822472"))
        assertFalse(Cpf.valido("529982247250"))
        assertFalse(Cpf.valido(""))
        assertFalse(Cpf.valido(null))
        assertFalse(Cpf.valido("abcdefghijk"))
    }

    @Test
    fun `formata progressivamente durante a digitacao`() {
        assertEquals("", Cpf.formatar(""))
        assertEquals("529", Cpf.formatar("529"))
        assertEquals("529.9", Cpf.formatar("5299"))
        assertEquals("529.982.2", Cpf.formatar("5299822"))
        assertEquals("529.982.247-25", Cpf.formatar("52998224725"))
        assertEquals("529.982.247-25", Cpf.formatar("529.982.247-25"))
        assertEquals("529.982.247-25", Cpf.formatar("529982247259999"))
    }

    @Test
    fun `apenasDigitos ignora mascara e texto`() {
        assertEquals("52998224725", Cpf.apenasDigitos("529.982.247-25"))
        assertEquals("", Cpf.apenasDigitos(null))
        assertEquals("123", Cpf.apenasDigitos("a1b2c3"))
    }
}
