package com.example.defsadigital.trilha

import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test

class SelecaoMateriasTest {
    private val completa = TrilhaConfig(
        titulo = "Teste",
        ordem = listOf("um", "dois", "gibi"),
        questoesPorTema = mapOf("um" to listOf(0, 1), "dois" to listOf(0, 1), "gibi" to listOf(0))
    )

    @Test fun selecaoPreservaOrdemECalculaQuestõesSelecionadas() {
        val config = completa.paraTemas(listOf("gibi", "um"))
        assertEquals(listOf("um", "gibi"), config.ordem)
        assertEquals(3, config.totalQuestoes)
        assertEquals(3, config.minimoAcertos)
        val estado = TrilhaEngine.normalizar(ProgressoTrilha(temasSelecionados = config.ordem), config)
        assertEquals(setOf("um", "gibi"), estado.temas.keys)
        assertEquals(3, TrilhaEngine.resultado(estado, config).total)
    }

    @Test(expected = IllegalArgumentException::class)
    fun selecaoVaziaNaoCriaTrilha() {
        completa.paraTemas(emptyList())
    }

    @Test fun progressoAntigoContinuaComTodosOsTemas() {
        val antigo = Gson().fromJson("{}", ProgressoTrilha::class.java)
        assertNull(antigo.temasSelecionados)
        assertTrue(antigo.certificadoDaTentativa)
        assertEquals(5, completa.paraTemas(antigo.temasSelecionados).totalQuestoes)
    }

    @Test fun novaTentativaPodeEmitirCertificadoMesmoComNotaAnteriorMaior() {
        val config = completa.paraTemas(listOf("gibi"))
        val anterior = Certificado(codigo = "ANTIGO", percentual = 100.0, temas = listOf("Outro"))
        val concluido = TrilhaEngine.normalizar(
            ProgressoTrilha(
                certificado = anterior,
                certificadoDaTentativa = false,
                temasSelecionados = config.ordem,
                temas = mapOf("gibi" to TemaProgresso(true, listOf(QuestaoProgresso(0, 1, true, 1))))
            ), config
        )
        val novo = TrilhaEngine.criarCertificado(concluido, config, "Ana", "NOVO", "2026-12-07", temas = listOf("Gibi"))
        assertEquals("NOVO", novo.certificado?.codigo)
        assertEquals(listOf("Gibi"), novo.certificado?.temas)
        assertTrue(novo.certificadoDaTentativa)
    }
    @Test fun temaComTresQuestoesExigeTodasAntesDeConcluir() {
        val config = TrilhaConfig(
            titulo = "Marco Civil",
            ordem = listOf("marco_civil"),
            questoesPorTema = mapOf("marco_civil" to listOf(0, 1, 2))
        )
        var estado = TrilhaEngine.normalizar(ProgressoTrilha(), config)
        repeat(2) { slot ->
            estado = TrilhaEngine.registrarTentativa(estado, config, "marco_civil", slot, 0, 0).estado
        }
        assertFalse(TrilhaEngine.trilhaConcluida(estado, config))
        estado = TrilhaEngine.registrarTentativa(estado, config, "marco_civil", 2, 0, 0).estado
        assertTrue(TrilhaEngine.trilhaConcluida(estado, config))
        assertEquals(3, TrilhaEngine.resultado(estado, config).total)
    }

}
