package com.example.defsadigital.trilha

import com.google.gson.annotations.SerializedName

/**
 * Contrato de `assets/trilha_integracao.json`.
 *
 * Regra de ouro: este modelo nao depende de Android nem das classes `Conteudo`/`Quiz`
 * (que ficam no pacote raiz do app). Assim ele pode ser testado em JVM pura.
 */
data class TrilhaConfig(
    val versao: Int = VERSAO_ATUAL,
    val titulo: String = "",
    val subtitulo: String = "",
    @SerializedName("tentativas_por_questao") val tentativasPorQuestao: Int = 4,
    @SerializedName("percentual_aprovacao") val percentualAprovacao: Int = 70,
    val contaApenasPrimeiraTentativa: Boolean = false,
    val ordem: List<String> = emptyList(),
    @SerializedName("questoes_por_tema") val questoesPorTema: Map<String, List<Int>> = emptyMap()
) {
    val totalQuestoes: Int
        get() = ordem.sumOf { questoesPorTema[it]?.size ?: 0 }

    /**
     * Menor numero inteiro de acertos que atinge o percentual configurado.
     * Ex.: 70% de 32 = 22,4 -> 23 acertos (nunca arredondar para baixo).
     */
    val minimoAcertos: Int
        get() = if (totalQuestoes == 0) 0
        else (percentualAprovacao * totalQuestoes + 99) / 100

    fun indicesDoTema(chave: String): List<Int> = questoesPorTema[chave].orEmpty()

    fun paraTemas(selecionados: List<String>?): TrilhaConfig {
        if (selecionados == null) return this
        val escolhidos = ordem.filter { it in selecionados }
        require(escolhidos.isNotEmpty()) { "Selecione ao menos uma matéria válida." }
        return copy(ordem = escolhidos)
    }

    companion object {
        const val VERSAO_ATUAL = 1

        /** 17 temas de conteudo + o gibi como tema final (18). */
        const val TEMAS_ESPERADOS = 18

        /** Cada tema tem entre 1 e 3 questoes; o gibi traz 1 (o exercicio do Pix). */
        const val QUESTOES_MIN_POR_TEMA = 1
        const val QUESTOES_POR_TEMA = 3
    }
}

/**
 * Projecao minima de uma questao para a validacao da configuracao.
 * Mapeada a partir de `Quiz` pelo `ContentRepository`.
 */
data class QuestaoConfig(
    val pergunta: String = "",
    val opcoes: List<String> = emptyList(),
    @SerializedName("resposta_correta") val respostaCorreta: Int = -1,
    val feedback: String? = null
)

data class ResultadoValidacaoTrilha(val erros: List<String>) {
    val valido: Boolean get() = erros.isEmpty()
    val mensagem: String get() = erros.joinToString(" ")
}

/**
 * Valida o JSON real contra os bancos de questoes e o conteudo.
 * Nao lanca excecao: devolve a lista de erros para a UI mostrar uma mensagem amigavel.
 */
object TrilhaConfigValidator {

    fun validar(
        config: TrilhaConfig,
        chavesDeConteudo: Set<String>,
        bancoDeQuestoes: (String) -> List<QuestaoConfig>
    ): ResultadoValidacaoTrilha {
        val erros = mutableListOf<String>()

        if (config.versao != TrilhaConfig.VERSAO_ATUAL) {
            erros += "Versao da trilha nao suportada: ${config.versao}."
        }
        if (config.titulo.isBlank()) {
            erros += "A trilha esta sem titulo."
        }
        if (config.ordem.size != TrilhaConfig.TEMAS_ESPERADOS) {
            erros += "A ordem deve ter ${TrilhaConfig.TEMAS_ESPERADOS} temas; encontrado ${config.ordem.size}."
        }
        if (config.ordem.distinct().size != config.ordem.size) {
            erros += "A ordem contem temas duplicados."
        }
        if (config.tentativasPorQuestao < 1) {
            erros += "O numero de tentativas por questao deve ser pelo menos 1."
        }
        if (config.percentualAprovacao !in 0..100) {
            erros += "O percentual de aprovacao deve estar entre 0 e 100."
        }

        config.ordem.forEach { chave ->
            if (chave !in chavesDeConteudo) {
                erros += "O tema '$chave' nao existe em conteudo.json."
            }

            val indices = config.questoesPorTema[chave]
            if (indices == null ||
                indices.size !in TrilhaConfig.QUESTOES_MIN_POR_TEMA..TrilhaConfig.QUESTOES_POR_TEMA
            ) {
                erros += "O tema '$chave' deve ter entre ${TrilhaConfig.QUESTOES_MIN_POR_TEMA} e ${TrilhaConfig.QUESTOES_POR_TEMA} questoes configuradas."
                return@forEach
            }
            if (indices.distinct().size != indices.size) {
                erros += "O tema '$chave' repete o mesmo indice de questao."
            }

            val questoes = bancoDeQuestoes(chave)
            indices.forEach { indice ->
                if (indice < 0) {
                    erros += "O tema '$chave' tem indice de questao negativo ($indice)."
                    return@forEach
                }
                val questao = questoes.getOrNull(indice)
                if (questao == null) {
                    erros += "O tema '$chave' nao tem a questao de indice $indice (banco com ${questoes.size})."
                    return@forEach
                }
                if (questao.pergunta.isBlank()) {
                    erros += "A questao $indice do tema '$chave' esta sem pergunta."
                }
                if (questao.opcoes.size < 2) {
                    erros += "A questao $indice do tema '$chave' precisa de pelo menos 2 opcoes."
                }
                if (questao.respostaCorreta !in questao.opcoes.indices) {
                    erros += "A questao $indice do tema '$chave' tem resposta correta fora do intervalo."
                }
            }
        }

        return ResultadoValidacaoTrilha(erros.distinct())
    }
}
