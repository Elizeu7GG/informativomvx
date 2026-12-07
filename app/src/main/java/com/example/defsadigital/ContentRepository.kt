package com.example.defsadigital // Verifique se o nome do pacote está correto

import android.content.Context
import android.util.Log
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

    /**
     * Carrega os dados dos arquivos JSON. Só executa uma vez.
     */
    fun carregarDados(context: Context) {
        // Se as listas já têm dados, não faz nada para evitar recarregar desnecessariamente.
        if (conteudos.isNotEmpty() && quizzes.isNotEmpty()) {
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
            quizzes = avaliacoes + ("engenharia_social" to social)
        } catch (ioException: IOException) {
            Log.e("ContentRepository_Debug", "Não foi possível abrir as avaliações dos cursos.", ioException)
        } catch (e: Exception) {
            Log.e("ContentRepository_Debug", "Falha ao processar as avaliações dos cursos.", e)
        }
    }

    /**
     * Retorna um único item de conteúdo baseado na sua chave.
     */
    fun getConteudoPorChave(chave: String): Conteudo? {
        return conteudos.find { it.chave == chave }
    }

    fun getAvaliacao(chave: String): List<Quiz> = quizzes[chave].orEmpty()
}
