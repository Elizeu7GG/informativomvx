package com.example.defsadigital.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Banco local do app (SQLite nativo, sem Room/KSP — ver PLANO_E_ESTADO.md secao 2.4).
 *
 * Tabelas:
 * - `senhas`: credencial de acesso com hash (nunca texto simples).
 * - `certificados_emitidos`: apenas codigo, nome, data e temas (a pedido do proprietario).
 */
class MvxDb private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, NOME, null, VERSAO) {

    override fun onCreate(db: SQLiteDatabase) {
        criarUsuarios(db)
        db.execSQL(
            """
            CREATE TABLE senhas (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                email TEXT NOT NULL UNIQUE,
                hash TEXT NOT NULL,
                atualizada_em TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE certificados_emitidos (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                codigo TEXT NOT NULL UNIQUE,
                nome TEXT NOT NULL,
                data TEXT NOT NULL,
                temas TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, versaoAntiga: Int, versaoNova: Int) {
        if (versaoAntiga < 2) criarUsuarios(db)
    }

    private fun criarUsuarios(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE usuarios (
                _id INTEGER PRIMARY KEY AUTOINCREMENT,
                nome TEXT NOT NULL COLLATE NOCASE UNIQUE,
                senha_hash TEXT NOT NULL,
                temas TEXT NOT NULL
            )
        """.trimIndent())
    }

    companion object {
        private const val NOME = "mvx.db"
        private const val VERSAO = 2

        @Volatile
        private var instancia: MvxDb? = null

        fun instance(context: Context): MvxDb =
            instancia ?: synchronized(this) {
                instancia ?: MvxDb(context).also { instancia = it }
            }
    }
}