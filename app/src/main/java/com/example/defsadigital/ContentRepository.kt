package com.example.defsadigital // Verifique se o nome do pacote está correto

import android.content.Context
import android.util.Log
import com.example.defsadigital.trilha.QuestaoConfig
import com.example.defsadigital.trilha.TrilhaConfig
import com.example.defsadigital.trilha.TrilhaConfigValidator
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.IOException

/**
 * Um objeto singleton (repositório) que gerencia o acesso aos dados do aplicativo.
 * Ele lê os arquivos JSON da pasta /assets uma única vez e os mantém em memória
 * para acesso rápido por outras partes do app, como os Fragments.
 */
object ContentRepository {

    // Listas para guardar os dados em memória depois de lidos.
    private var conteudos: List<Conteudo> = emptyList()
    private var quizzes: Map<String, List<Quiz>> = emptyMap()
    private var trilhaConfig: TrilhaConfig? = null
    private var trilhaConfigErro: String? = null

    /**
     * Carrega os dados dos arquivos JSON. Só executa uma vez.
     */
    fun carregarDados(context: Context) {
        // Se as listas já têm dados, não faz nada para evitar recarregar desnecessariamente.
        if (conteudos.isNotEmpty() && quizzes.isNotEmpty() && trilhaConfig != null) {
            return
        }

        Log.d("ContentRepository_Debug", "Iniciando o carregamento dos dados dos assets...")
        val gson = Gson()

        // Carrega o conteúdo do treinamento (conteudo.json)
        try {
            val jsonConteudo = context.assets.open("conteudo.json").bufferedReader().use { it.readText() }
            val tipoListaConteudos = object : TypeToken<List<Conteudo>>() {}.type
            conteudos = gson.fromJson(jsonConteudo, tipoListaConteudos)
            Log.d("ContentRepository_Debug", "Arquivo 'conteudo.json' carregado com sucesso. Total de itens: ${conteudos.size}")
        } catch (ioException: IOException) {
            Log.e("ContentRepository_Debug", "ERRO FATAL: Não foi possível encontrar ou abrir 'conteudo.json' na pasta assets!", ioException)
        } catch (e: Exception) {
            Log.e("ContentRepository_Debug", "ERRO FATAL: Falha ao processar o 'conteudo.json'. Verifique a sintaxe.", e)
        }

        // Carrega as avaliações dos cursos e o questionário original de Engenharia Social.
        try {
            val jsonCursos = context.assets.open("avaliacoes_cursos.json")
                .bufferedReader().use { it.readText() }
            val tipoCursos = object : TypeToken<Map<String, List<Quiz>>>() {}.type
            val avaliacoes: Map<String, List<Quiz>> = gson.fromJson(jsonCursos, tipoCursos)
            val jsonSocial = context.assets.open("questionario_engenharia_social.json")
                .bufferedReader().use { it.readText() }
            val tipoListaQuiz = object : TypeToken<List<Quiz>>() {}.type
            val social: List<Quiz> = gson.fromJson(jsonSocial, tipoListaQuiz)
            val jsonGibi = context.assets.open("questionario_gibi.json")
                .bufferedReader().use { it.readText() }
            val gibi: List<Quiz> = gson.fromJson(jsonGibi, tipoListaQuiz)
            quizzes = avaliacoes +
                ("engenharia_social" to social) +
                ("gibi" to gibi)
        } catch (ioException: IOException) {
            Log.e("ContentRepository_Debug", "Não foi possível abrir as avaliações dos cursos.", ioException)
        } catch (e: Exception) {
            Log.e("ContentRepository_Debug", "Falha ao processar as avaliações dos cursos.", e)
        }

        carregarTrilha(context, gson)
    }

    /**
     * Carrega e valida a configuração da trilha de integração/reintegração.
     * Se o JSON estiver inválido, guarda a mensagem em [trilhaConfigErro] e deixa
     * [trilhaConfig] nulo para a UI mostrar "Trilha indisponível" sem quebrar.
     */
    private fun carregarTrilha(context: Context, gson: Gson) {
        try {
            val json = context.assets.open("trilha_integracao.json")
                .bufferedReader().use { it.readText() }
            val config = gson.fromJson(json, TrilhaConfig::class.java)
            if (config == null) {
                trilhaConfig = null
                trilhaConfigErro = "A configuração da trilha está vazia."
                return
            }

            val validacao = TrilhaConfigValidator.validar(
                config = config,
                chavesDeConteudo = conteudos.map { it.chave }.toSet()
            ) { chave ->
                getAvaliacao(chave).map {
                    QuestaoConfig(
                        pergunta = it.pergunta,
                        opcoes = it.opcoes,
                        respostaCorreta = it.resposta_correta,
                        feedback = it.feedback
                    )
                }
            }

            if (validacao.valido) {
                trilhaConfig = config
                trilhaConfigErro = null
                Log.d(
                    "ContentRepository_Debug",
                    "Trilha carregada: ${config.ordem.size} temas, ${config.totalQuestoes} questões."
                )
            } else {
                trilhaConfig = null
                trilhaConfigErro = validacao.mensagem
                Log.e("ContentRepository_Debug", "Configuração da trilha inválida: ${validacao.mensagem}")
            }
        } catch (ioException: IOException) {
            trilhaConfig = null
            trilhaConfigErro = "Não foi possível abrir a configuração da trilha."
            Log.e("ContentRepository_Debug", "Falha ao abrir trilha_integracao.json.", ioException)
        } catch (e: Exception) {
            trilhaConfig = null
            trilhaConfigErro = "Falha ao processar a configuração da trilha."
            Log.e("ContentRepository_Debug", "Falha ao processar trilha_integracao.json.", e)
        }
    }

    /**
     * Retorna um único item de conteúdo baseado na sua chave.
     */
    fun getConteudoPorChave(chave: String): Conteudo? {
        return conteudos.find { it.chave == chave }
    }

    fun getAvaliacao(chave: String): List<Quiz> = quizzes[chave].orEmpty()

    fun getTrilhaConfig(): TrilhaConfig? = trilhaConfig

    fun getTrilhaConfigErro(): String? = trilhaConfigErro

    /**
     * Duas questões do tema, na ordem configurada em trilha_integracao.json.
     * Devolve lista vazia se a configuração ainda não foi carregada ou é inválida.
     */
    fun getQuestoesSelecionadas(chave: String): List<Quiz> {
        val config = trilhaConfig ?: return emptyList()
        val banco = getAvaliacao(chave)
        return config.indicesDoTema(chave).mapNotNull { banco.getOrNull(it) }
    }

    /**
     * Versao tipada para a UI da trilha, sem expor a classe `Quiz` (pacote raiz)
     * para os pacotes `ui.*`.
     */
    fun getQuestoesConfiguradas(chave: String): List<QuestaoConfig> {
        val config = trilhaConfig ?: return emptyList()
        val banco = getAvaliacao(chave)
        return config.indicesDoTema(chave).mapNotNull { indice ->
            banco.getOrNull(indice)?.let {
                QuestaoConfig(
                    pergunta = it.pergunta,
                    opcoes = it.opcoes,
                    respostaCorreta = it.resposta_correta,
                    feedback = it.feedback
                )
            }
        }
    }
}
