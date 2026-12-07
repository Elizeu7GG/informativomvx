package com.example.defsadigital.trilha

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrilhaEngineTest {

    private fun config(temas: Int = 16, tentativas: Int = 4): TrilhaConfig {
        val ordem = (1..temas).map { "tema$it" }
        return TrilhaConfig(
            titulo = "Trilha de teste",
            tentativasPorQuestao = tentativas,
            percentualAprovacao = 70,
            ordem = ordem,
            questoesPorTema = ordem.associateWith { listOf(0, 1) }
        )
    }

    private fun estadoComAcertos(config: TrilhaConfig, acertos: Int): ProgressoTrilha {
        var restantes = acertos
        val temas = config.ordem.associateWith { chave ->
            val questoes = config.indicesDoTema(chave).map { indice ->
                val acertou = restantes > 0
                if (acertou) restantes--
                QuestaoProgresso(
                    indice = indice,
                    tentativas = 1,
                    acertou = acertou,
                    tentativaDoAcerto = if (acertou) 1 else null
                )
            }
            TemaProgresso(concluido = true, questoes = questoes)
        }
        return TrilhaEngine.normalizar(
            ProgressoTrilha(temas = temas),
            config
        )
    }

    @Test
    fun `acerto na primeira tentativa encerra a questao`() {
        val config = config()
        val estado = TrilhaEngine.normalizar(ProgressoTrilha(), config)
        val resultado = TrilhaEngine.registrarTentativa(estado, config, "tema1", 0, 1, 1)

        assertTrue(resultado.aplicada)
        assertTrue(resultado.acertou)
        assertEquals(1, resultado.tentativas)
        assertTrue(resultado.encerrada)
        assertFalse(resultado.podeTentarNovamente)
    }

    @Test
    fun `acerto na quarta tentativa conta como acerto`() {
        val config = config()
        var estado = TrilhaEngine.normalizar(ProgressoTrilha(), config)

        repeat(3) {
            val errada = TrilhaEngine.registrarTentativa(estado, config, "tema1", 0, 0, 1)
            estado = errada.estado
            assertTrue(errada.podeTentarNovamente)
            assertFalse(errada.encerrada)
        }

        val quarta = TrilhaEngine.registrarTentativa(estado, config, "tema1", 0, 1, 1)
        assertTrue(quarta.acertou)
        assertEquals(4, quarta.tentativas)
        assertTrue(quarta.encerrada)
        assertEquals(1, TrilhaEngine.resultado(quarta.estado, config).acertos)
    }

    @Test
    fun `quatro erros encerram a questao e revelam a resposta`() {
        val config = config()
        var estado = TrilhaEngine.normalizar(ProgressoTrilha(), config)
        var ultimo: ResultadoTentativa? = null

        repeat(4) {
            ultimo = TrilhaEngine.registrarTentativa(estado, config, "tema1", 0, 0, 1)
            estado = ultimo!!.estado
        }

        assertNotNull(ultimo)
        assertFalse(ultimo!!.acertou)
        assertEquals(4, ultimo!!.tentativas)
        assertTrue(ultimo!!.encerrada)
        assertTrue(ultimo!!.revelarResposta)
        assertEquals(0, TrilhaEngine.resultado(estado, config).acertos)
    }

    @Test
    fun `quinta tentativa e recusada e nao altera o estado`() {
        val config = config()
        var estado = TrilhaEngine.normalizar(ProgressoTrilha(), config)
        repeat(4) {
            estado = TrilhaEngine.registrarTentativa(estado, config, "tema1", 0, 0, 1).estado
        }

        val quinta = TrilhaEngine.registrarTentativa(estado, config, "tema1", 0, 1, 1)
        assertFalse(quinta.aplicada)
        assertEquals(4, quinta.tentativas)
        assertEquals(estado, quinta.estado)
    }

    @Test
    fun `22 acertos de 32 reprovam`() {
        val config = config()
        val resultado = TrilhaEngine.resultado(estadoComAcertos(config, 22), config)

        assertEquals(22, resultado.acertos)
        assertEquals(32, resultado.total)
        assertEquals(68.75, resultado.percentual, 0.001)
        assertFalse(resultado.aprovado)
        assertEquals(23, resultado.minimoAcertos)
    }

    @Test
    fun `23 acertos de 32 aprovam`() {
        val config = config()
        val resultado = TrilhaEngine.resultado(estadoComAcertos(config, 23), config)

        assertEquals(23, resultado.acertos)
        assertEquals(71.875, resultado.percentual, 0.001)
        assertTrue(resultado.aprovado)
    }

    @Test
    fun `32 acertos aprovam e 0 acerto reprova`() {
        val config = config()
        assertTrue(TrilhaEngine.resultado(estadoComAcertos(config, 32), config).aprovado)
        assertFalse(TrilhaEngine.resultado(estadoComAcertos(config, 0), config).aprovado)
    }

    @Test
    fun `conta apenas a primeira tentativa quando configurado`() {
        val config = config().copy(contaApenasPrimeiraTentativa = true)
        val estado = estadoComAcertos(config, 23)
            .let { TrilhaEngine.normalizar(it, config) }
        // estadoComAcertos grava todos os acertos na 1a tentativa; deve continuar aprovado.
        assertTrue(TrilhaEngine.resultado(estado, config).aprovado)
    }

    @Test
    fun `normalizar preserva tentativas e conclui tema com duas questoes encerradas`() {
        val config = config()
        var estado = TrilhaEngine.normalizar(ProgressoTrilha(), config)
        estado = TrilhaEngine.registrarTentativa(estado, config, "tema1", 0, 1, 1).estado
        estado = TrilhaEngine.registrarTentativa(estado, config, "tema1", 1, 0, 0).estado

        val normalizado = TrilhaEngine.normalizar(estado, config)
        assertEquals(1, normalizado.temas["tema1"]?.questoes?.get(0)?.tentativas)
        assertTrue(normalizado.temas["tema1"]?.concluido == true)
        assertEquals(1, normalizado.temaAtual)
    }

    @Test
    fun `serializacao com Gson preserva o estado`() {
        val config = config()
        var estado = TrilhaEngine.normalizar(ProgressoTrilha(), config)
        estado = TrilhaEngine.registrarTentativa(estado, config, "tema2", 0, 1, 1).estado
        estado = estado.copy(
            colaborador = Colaborador(
                nome = "Maria da Silva",
                email = "maria@mvx.com",
                cpf = "52998224725"
            ),
            certificado = Certificado(
                codigo = "MVX-20261207-ABC123",
                emitidoEm = "2026-12-07",
                nome = "Maria da Silva",
                cpf = "52998224725",
                percentual = 71.875,
                acertos = 23,
                totalQuestoes = 32
            )
        )

        val gson = Gson()
        val json = gson.toJson(estado)
        val voltou = gson.fromJson(json, ProgressoTrilha::class.java)

        assertEquals(estado, voltou)
    }

    @Test
    fun `reiniciar zera respostas e mantem certificado`() {
        val config = config()
        var estado = estadoComAcertos(config, 32)
        estado = TrilhaEngine.criarCertificado(
            estado, config, "Maria", "MVX-20261207-ABC123", "2026-12-07"
        )
        assertNotNull(estado.certificado)

        val reiniciado = TrilhaEngine.reiniciar(estado, config)
        assertEquals(0, reiniciado.temaAtual)
        assertEquals(0, reiniciado.totalAcertos)
        assertFalse(reiniciado.aprovado)
        assertNotNull(reiniciado.certificado)
        assertTrue(reiniciado.temas.values.all { tema ->
            tema.questoes.all { it.tentativas == 0 && !it.acertou }
        })
    }

    @Test
    fun `certificado exige aprovacao e preserva a melhor nota`() {
        val config = config()
        val reprovado = estadoComAcertos(config, 22)
        assertTrue(
            TrilhaEngine.criarCertificado(reprovado, config, "Maria", "X", "2026-12-07")
                .certificado == null
        )

        val aprovado = estadoComAcertos(config, 23)
        val comCertificado = TrilhaEngine.criarCertificado(
            aprovado, config, "Maria", "MVX-1", "2026-12-07", cpf = "52998224725"
        )
        assertNotNull(comCertificado.certificado)
        assertEquals("52998224725", comCertificado.certificado?.cpf)

        val melhor = TrilhaEngine.criarCertificado(
            estadoComAcertos(config, 32), config, "Maria", "MVX-2", "2026-12-08"
        )
        val preservado = TrilhaEngine.criarCertificado(
            melhor, config, "Maria", "MVX-3", "2026-12-09"
        )
        assertEquals("MVX-2", preservado.certificado?.codigo)
    }

    @Test
    fun `configuracao invalida acusa tema sem questoes`() {
        val config = config()
        val banco = config.ordem.associateWith { chave ->
            if (chave == "tema2") emptyList()
            else listOf(
                QuestaoConfig("Q1", listOf("A", "B"), 0),
                QuestaoConfig("Q2", listOf("A", "B"), 1)
            )
        }
        val resultado = TrilhaConfigValidator.validar(
            config = config,
            chavesDeConteudo = config.ordem.toSet()
        ) { banco[it].orEmpty() }

        assertFalse(resultado.valido)
        assertTrue(resultado.mensagem.contains("tema2", ignoreCase = true))
    }
}
