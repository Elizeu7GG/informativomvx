package com.example.defsadigital // Substitua pelo seu pacote, se for diferente

data class Conteudo(
    val chave: String,
    val titulo: String,
    val chave_imagem: String,
    val texto: String,
    val texto_apos_banners: String? = null
)
