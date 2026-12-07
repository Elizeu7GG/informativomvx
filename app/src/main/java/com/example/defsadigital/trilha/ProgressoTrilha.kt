package com.example.defsadigital.trilha

import com.google.gson.annotations.SerializedName

/**
 * Estado serializavel da trilha (SharedPreferences `trilha_progresso`, chave `estado_v1`).
 *
 * `totalAcertos`, `totalQuestoes`, `percentual` e `aprovado` sao campos derivados:
 * sempre que o estado passa pelo [TrilhaEngine] eles sao recalculados. Persistir esses
 * campos ajuda a depurar, mas a fonte da verdade sao as respostas em [temas].
 */
data class ProgressoTrilha(
    val versao: Int = VERSAO_ATUAL,
    val colaborador: Colaborador? = null,
    @SerializedName("tema_atual") val temaAtual: Int = 0,
    val temas: Map<String, TemaProgresso> = emptyMap(),
    @SerializedName("total_acertos") val totalAcertos: Int = 0,
    @SerializedName("total_questoes") val totalQuestoes: Int = 0,
    val percentual: Double = 0.0,
    val aprovado: Boolean = false,
    val certificado: Certificado? = null,
    @SerializedName("temas_selecionados") val temasSelecionados: List<String>? = null,
    @SerializedName("certificado_da_tentativa") val certificadoDaTentativa: Boolean = true
) {
    companion object {
        const val VERSAO_ATUAL = 1
    }

    fun tema(chave: String): TemaProgresso = temas[chave] ?: TemaProgresso()
}

data class Colaborador(
    val nome: String = "",
    val email: String = "",
    val cpf: String = ""
)

data class TemaProgresso(
    val concluido: Boolean = false,
    val questoes: List<QuestaoProgresso> = emptyList()
)

data class QuestaoProgresso(
    val indice: Int = 0,
    val tentativas: Int = 0,
    val acertou: Boolean = false,
    @SerializedName("tentativa_do_acerto") val tentativaDoAcerto: Int? = null
) {
    fun encerrada(limiteTentativas: Int): Boolean =
        acertou || tentativas >= limiteTentativas
}

data class Certificado(
    val codigo: String = "",
    @SerializedName("emitido_em") val emitidoEm: String = "",
    val nome: String = "",
    val cpf: String = "",
    val percentual: Double = 0.0,
    val acertos: Int = 0,
    @SerializedName("total_questoes") val totalQuestoes: Int = 0,
    val temas: List<String>? = null
)

/** Resultado agregado dos temas da trilha. */
data class ResultadoTrilha(
    val acertos: Int,
    val total: Int,
    val percentual: Double,
    val aprovado: Boolean,
    val minimoAcertos: Int
)

/** Resultado de uma tentativa de resposta. */
data class ResultadoTentativa(
    val estado: ProgressoTrilha,
    val aplicada: Boolean,
    val acertou: Boolean,
    val tentativas: Int,
    val limite: Int,
    val encerrada: Boolean,
    val podeTentarNovamente: Boolean,
    val revelarResposta: Boolean
)
