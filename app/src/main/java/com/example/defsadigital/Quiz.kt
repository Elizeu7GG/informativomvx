package com.example.defsadigital // Substitua pelo seu pacote, se for diferente

data class Quiz(
    val pergunta: String,
    val opcoes: List<String>,
    val resposta_correta: Int,
    val feedback: String? = null
)
