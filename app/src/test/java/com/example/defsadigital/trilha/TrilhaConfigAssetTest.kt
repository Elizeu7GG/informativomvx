package com.example.defsadigital.trilha

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Valida os assets reais do app sem depender de emulador.
 * Roda em JVM: o diretorio de trabalho do teste e a pasta `app`.
 */
class TrilhaConfigAssetTest {

    private data class ConteudoJson(val chave: String = "")

    private val assets: File = listOf(
        File("src/main/assets"),
        File("app/src/main/assets")
    ).firstOrNull { it.isDirectory }
        ?: error("Pasta de assets nao encontrada a partir de ${File(".").absolutePath}")

    private fun configReal(): TrilhaConfig =
        Gson().fromJson(
            assets.resolve("trilha_integracao.json").readText(Charsets.UTF_8),
            TrilhaConfig::class.java
        )

    private fun conteudosReais(): List<ConteudoJson> {
        val tipo = object : TypeToken<List<ConteudoJson>>() {}.type
        return Gson().fromJson(
            assets.resolve("conteudo.json").readText(Charsets.UTF_8),
            tipo
        )
    }

    private fun bancosReais(): Map<String, List<QuestaoConfig>> {
        val gson = Gson()
        val tipoMapa = object : TypeToken<Map<String, List<QuestaoConfig>>>() {}.type
        val tipoLista = object : TypeToken<List<QuestaoConfig>>() {}.type
        val avaliacoes: Map<String, List<QuestaoConfig>> = gson.fromJson(
            assets.resolve("avaliacoes_cursos.json").readText(Charsets.UTF_8),
            tipoMapa
        )
        val social: List<QuestaoConfig> = gson.fromJson(
            assets.resolve("questionario_engenharia_social.json").readText(Charsets.UTF_8),
            tipoLista
        )
        val gibi: List<QuestaoConfig> = gson.fromJson(
            assets.resolve("questionario_gibi.json").readText(Charsets.UTF_8),
            tipoLista
        )
        return avaliacoes + ("engenharia_social" to social) + ("gibi" to gibi)
    }

    @Test
    fun `configuracao real passa na validacao`() {
        val config = configReal()
        val bancos = bancosReais()
        val resultado = TrilhaConfigValidator.validar(
            config = config,
            chavesDeConteudo = conteudosReais().map { it.chave }.toSet()
        ) { bancos[it].orEmpty() }

        assertTrue(resultado.mensagem, resultado.valido)
        assertEquals(18, config.ordem.size)
        assertEquals(18, config.ordem.distinct().size)
        assertEquals(36, config.totalQuestoes)
        assertEquals(26, config.minimoAcertos)
        config.ordem.forEach { chave ->
            val esperadas = when (chave) {
                "gibi" -> 1
                "marco_civil" -> 3
                else -> 2
            }
            assertEquals("Tema $chave", esperadas, config.indicesDoTema(chave).size)
        }
    }

    @Test
    fun `gibi e o ultimo tema da ordem`() {
        assertEquals("gibi", configReal().ordem.last())
    }

    @Test
    fun `configuracao real nao inclui a tela inicial`() {
        assertFalse(configReal().ordem.contains("inicio_corp"))
    }

    @Test
    fun `indice inexistente no banco real falha com mensagem clara`() {
        val original = configReal()
        val alterada = original.copy(
            questoesPorTema = original.questoesPorTema + ("pua" to listOf(0, 999))
        )
        val bancos = bancosReais()
        val resultado = TrilhaConfigValidator.validar(
            config = alterada,
            chavesDeConteudo = conteudosReais().map { it.chave }.toSet()
        ) { bancos[it].orEmpty() }

        assertFalse(resultado.valido)
        assertTrue(resultado.mensagem.contains("pua"))
        assertTrue(resultado.mensagem.contains("999"))
    }
}
