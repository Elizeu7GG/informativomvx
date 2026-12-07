package com.example.defsadigital.db

import android.content.ContentValues
import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class Usuario(val id: Long, val nome: String, val temas: List<String>)

class UsuariosRepository(context: Context) {
    private val banco = MvxDb.instance(context)
    private val gson = Gson()
    private val tipoTemas = object : TypeToken<List<String>>() {}.type

    fun cadastrar(nome: String, senha: String, temas: List<String>): Long {
        require(nome.isNotBlank() && senha.length >= 4 && temas.isNotEmpty())
        val valores = ContentValues().apply {
            put("nome", nome.trim())
            put("senha_hash", HashSenha.gerar(senha))
            put("temas", gson.toJson(temas))
        }
        return banco.writableDatabase.insertOrThrow("usuarios", null, valores)
    }

    fun autenticar(nome: String, senha: String): Usuario? {
        banco.readableDatabase.rawQuery(
            "SELECT _id, nome, senha_hash, temas FROM usuarios WHERE nome = ? COLLATE NOCASE",
            arrayOf(nome.trim())
        ).use { cursor ->
            if (!cursor.moveToFirst() || !HashSenha.confere(senha, cursor.getString(2))) return null
            val temas: List<String> = gson.fromJson(cursor.getString(3), tipoTemas)
            return Usuario(cursor.getLong(0), cursor.getString(1), temas)
        }
    }

    fun buscar(id: Long): Usuario? =
        listar().firstOrNull { it.id == id }

    fun atualizarTemas(id: Long, temas: List<String>) {
        require(temas.isNotEmpty())
        val valores = ContentValues().apply { put("temas", gson.toJson(temas)) }
        check(banco.writableDatabase.update("usuarios", valores, "_id = ?", arrayOf(id.toString())) == 1)
    }

    fun atualizarSenha(id: Long, senha: String) {
        require(senha.length >= 4)
        val valores = ContentValues().apply { put("senha_hash", HashSenha.gerar(senha)) }
        check(banco.writableDatabase.update("usuarios", valores, "_id = ?", arrayOf(id.toString())) == 1)
    }

    fun listar(): List<Usuario> {
        val usuarios = mutableListOf<Usuario>()
        banco.readableDatabase.rawQuery("SELECT _id, nome, temas FROM usuarios ORDER BY nome", null).use { cursor ->
            while (cursor.moveToNext()) {
                val temas: List<String> = gson.fromJson(cursor.getString(2), tipoTemas)
                usuarios.add(Usuario(cursor.getLong(0), cursor.getString(1), temas))
            }
        }
        return usuarios
    }
}
