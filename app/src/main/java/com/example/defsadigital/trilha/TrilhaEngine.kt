package com.example.defsadigital.trilha

/**
 * Regras puras da trilha: tentativas, conclusao de tema, pontuacao e certificado.
 *
 * Nao depende de Android, de SharedPreferences nem das classes do pacote raiz.
 * Toda funcao recebe e devolve [ProgressoTrilha] imutavel, o que facilita os testes
 * em JVM e evita efeitos colaterais escondidos na UI.
 */
object TrilhaEngine {

    /**
     * Alinha o estado salvo com a configuracao atual:
     * - cria as duas questoes de cada tema;
     * - preserva tentativas/acertos de indices que continuam configurados;
     * - reabre como "nao concluido" um tema que ainda tenha questao em aberto;
     * - pula temas ja concluidos para retomar no primeiro tema pendente.
     */
    fun normalizar(estado: ProgressoTrilha, config: TrilhaConfig): ProgressoTrilha {
        if (config.ordem.isEmpty()) return estado

        val temas = LinkedHashMap<String, TemaProgresso>()
        config.ordem.forEach { chave ->
            val anterior = estado.temas[chave]
            val porIndice = anterior?.questoes?.associateBy { it.indice }.orEmpty()
            val questoes = config.indicesDoTema(chave).map { indice ->
                porIndice[indice]?.copy(indice = indice) ?: QuestaoProgresso(indice = indice)
            }
            val todasEncerradas = questoes.isNotEmpty() &&
                questoes.all { it.encerrada(config.tentativasPorQuestao) }
            temas[chave] = TemaProgresso(
                concluido = anterior?.concluido == true || todasEncerradas,
                questoes = questoes
            )
        }

        var temaAtual = estado.temaAtual.coerceIn(0, config.ordem.lastIndex)
        while (temaAtual < config.ordem.lastIndex &&
            temas[config.ordem[temaAtual]]?.concluido == true
        ) {
            temaAtual++
        }

        return recalcular(
            estado.copy(
                versao = ProgressoTrilha.VERSAO_ATUAL,
                temaAtual = temaAtual,
                temas = temas
            ),
            config
        )
    }

    /**
     * Registra uma tentativa na questao [slot] (0 ou 1) do tema.
     * A 5a tentativa e recusada com `aplicada = false` e o estado nao muda.
     */
    fun registrarTentativa(
        estado: ProgressoTrilha,
        config: TrilhaConfig,
        temaChave: String,
        slot: Int,
        opcaoSelecionada: Int,
        respostaCorreta: Int
    ): ResultadoTentativa {
        val normalizado = normalizar(estado, config)
        val indice = config.indicesDoTema(temaChave).getOrNull(slot)
            ?: return recusada(normalizado, config, "Questao $slot inexistente no tema $temaChave.")
        val tema = normalizado.temas[temaChave]
            ?: return recusada(normalizado, config, "Tema $temaChave inexistente.")
        val questao = tema.questoes.find { it.indice == indice }
            ?: return recusada(normalizado, config, "Questao $indice inexistente no estado.")

        if (questao.encerrada(config.tentativasPorQuestao)) {
            return ResultadoTentativa(
                estado = normalizado,
                aplicada = false,
                acertou = questao.acertou,
                tentativas = questao.tentativas,
                limite = config.tentativasPorQuestao,
                encerrada = true,
                podeTentarNovamente = false,
                revelarResposta = !questao.acertou
            )
        }

        val tentativa = questao.tentativas + 1
        val acertou = opcaoSelecionada == respostaCorreta
        val atualizada = questao.copy(
            tentativas = tentativa,
            acertou = acertou,
            tentativaDoAcerto = if (acertou) tentativa else null
        )
        val questoes = tema.questoes.map { if (it.indice == indice) atualizada else it }
        val encerrada = atualizada.encerrada(config.tentativasPorQuestao)
        val temaConcluido = tema.concluido || questoes.all { it.encerrada(config.tentativasPorQuestao) }

        val temas = normalizado.temas.toMutableMap()
        temas[temaChave] = tema.copy(concluido = temaConcluido, questoes = questoes)
        val novoEstado = recalcular(normalizado.copy(temas = temas), config)

        return ResultadoTentativa(
            estado = novoEstado,
            aplicada = true,
            acertou = acertou,
            tentativas = tentativa,
            limite = config.tentativasPorQuestao,
            encerrada = encerrada,
            podeTentarNovamente = !acertou && tentativa < config.tentativasPorQuestao,
            revelarResposta = !acertou && tentativa >= config.tentativasPorQuestao
        )
    }

    /** Marca o tema como concluido (normalmente chamado depois da 2a questao encerrada). */
    fun marcarTemaConcluido(
        estado: ProgressoTrilha,
        config: TrilhaConfig,
        temaChave: String
    ): ProgressoTrilha {
        val normalizado = normalizar(estado, config)
        val tema = normalizado.temas[temaChave] ?: return normalizado
        val todasEncerradas = tema.questoes.isNotEmpty() &&
            tema.questoes.all { it.encerrada(config.tentativasPorQuestao) }
        if (!todasEncerradas) return normalizado

        val temas = normalizado.temas.toMutableMap()
        temas[temaChave] = tema.copy(concluido = true)
        return recalcular(normalizado.copy(temas = temas), config)
    }

    /** Avanca para o proximo tema somente se o atual estiver concluido. */
    fun avancarTema(estado: ProgressoTrilha, config: TrilhaConfig): ProgressoTrilha {
        if (config.ordem.isEmpty()) return estado
        val atual = estado.temaAtual.coerceIn(0, config.ordem.lastIndex)
        val chave = config.ordem[atual]
        if (estado.temas[chave]?.concluido != true) return estado
        if (atual >= config.ordem.lastIndex) return recalcular(estado, config)
        return recalcular(estado.copy(temaAtual = atual + 1), config)
    }

    /** Calcula acertos/percentual/aprovacao sem alterar o estado. */
    fun resultado(estado: ProgressoTrilha, config: TrilhaConfig): ResultadoTrilha {
        var acertos = 0
        config.ordem.forEach { chave ->
            val porIndice = estado.temas[chave]?.questoes?.associateBy { it.indice }.orEmpty()
            config.indicesDoTema(chave).forEach { indice ->
                val questao = porIndice[indice] ?: return@forEach
                if (contaComoAcerto(questao, config)) acertos++
            }
        }
        val total = config.totalQuestoes
        val percentual = if (total == 0) 0.0 else acertos * 100.0 / total
        val aprovado = total > 0 && acertos * 100 >= config.percentualAprovacao * total
        return ResultadoTrilha(
            acertos = acertos,
            total = total,
            percentual = percentual,
            aprovado = aprovado,
            minimoAcertos = config.minimoAcertos
        )
    }

    fun temasConcluidos(estado: ProgressoTrilha, config: TrilhaConfig): Int =
        config.ordem.count { estado.temas[it]?.concluido == true }

    fun trilhaConcluida(estado: ProgressoTrilha, config: TrilhaConfig): Boolean =
        config.ordem.isNotEmpty() && config.ordem.all { estado.temas[it]?.concluido == true }

    /**
     * Reinicia respostas e tentativas mantendo o colaborador e o certificado ja emitido.
     * A melhor nota fica preservada no certificado; uma nota menor nunca o apaga.
     */
    fun reiniciar(estado: ProgressoTrilha, config: TrilhaConfig): ProgressoTrilha {
        val zerado = ProgressoTrilha(
            versao = ProgressoTrilha.VERSAO_ATUAL,
            colaborador = estado.colaborador,
            temaAtual = 0,
            certificado = estado.certificado,
            certificadoDaTentativa = false
        )
        return normalizar(zerado, config)
    }

    /**
     * Emite o certificado se a trilha estiver aprovada. Se ja existe um certificado
     * com nota maior ou igual, ele e mantido (melhor resultado / primeira emissao).
     */
    fun criarCertificado(
        estado: ProgressoTrilha,
        config: TrilhaConfig,
        nome: String,
        codigo: String,
        dataIso: String,
        cpf: String = "",
        temas: List<String>? = null
    ): ProgressoTrilha {
        val resultado = resultado(estado, config)
        if (!resultado.aprovado) return estado
        val existente = estado.certificado
        if (estado.certificadoDaTentativa && existente != null && existente.percentual >= resultado.percentual) return estado

        val certificado = Certificado(
            codigo = codigo,
            emitidoEm = dataIso,
            nome = nome,
            cpf = cpf,
            percentual = resultado.percentual,
            acertos = resultado.acertos,
            totalQuestoes = resultado.total,
            temas = temas
        )
        return recalcular(estado.copy(certificado = certificado, certificadoDaTentativa = true), config)
    }

    private fun contaComoAcerto(questao: QuestaoProgresso, config: TrilhaConfig): Boolean {
        if (!questao.acertou) return false
        if (!config.contaApenasPrimeiraTentativa) return true
        return questao.tentativaDoAcerto == 1
    }

    private fun recalcular(estado: ProgressoTrilha, config: TrilhaConfig): ProgressoTrilha {
        val resultado = resultado(estado, config)
        return estado.copy(
            totalAcertos = resultado.acertos,
            totalQuestoes = resultado.total,
            percentual = resultado.percentual,
            aprovado = resultado.aprovado
        )
    }

    private fun recusada(
        estado: ProgressoTrilha,
        config: TrilhaConfig,
        motivo: String
    ): ResultadoTentativa {
        System.err.println("TrilhaEngine: tentativa recusada - $motivo")
        return ResultadoTentativa(
            estado = estado,
            aplicada = false,
            acertou = false,
            tentativas = 0,
            limite = config.tentativasPorQuestao,
            encerrada = false,
            podeTentarNovamente = false,
            revelarResposta = false
        )
    }
}
