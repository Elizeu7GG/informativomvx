package com.example.defsadigital.db

import android.content.Context

/**
 * Acesso a tabela `certificados_emitidos`.
 *
 * Guarda apenas o minimo pedido pelo proprietario: codigo, nome, data e
 * temas abordados (titulos). Nao guarda CPF nem percentual.
 */
class CertificadosRepository(context: Context) {

    private val db = MvxDb.instance(context)

    /**
     * Registra um certificado emitido. Codigo duplicado e ignorado
     * (UNIQUE em `codigo`), pois a emissao acontece uma vez por trilha.
     */
    fun registrar(codigo: String, nome: String, data: String, temas: String) {
        db.writableDatabase.execSQL(
            "INSERT OR IGNORE INTO certificados_emitidos (codigo, nome, data, temas) VALUES (?, ?, ?, ?)",
            arrayOf(codigo, nome, data, temas)
        )
    }
    fun buscarTemas(codigo: String): List<String>? {
        db.readableDatabase.rawQuery(
            "SELECT temas FROM certificados_emitidos WHERE codigo = ?",
            arrayOf(codigo)
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return cursor.getString(0).split("; ").filter { it.isNotBlank() }
        }
    }

}