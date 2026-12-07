package com.example.defsadigital

import android.content.Context
import com.example.defsadigital.db.Usuario

object Sessao {
    private fun prefs(context: Context) = context.getSharedPreferences("sessao", Context.MODE_PRIVATE)

    fun iniciarAdmin(context: Context) {
        prefs(context).edit().clear().putBoolean("admin", true).apply()
    }

    fun iniciarUsuario(context: Context, usuario: Usuario) {
        prefs(context).edit().clear().putLong("usuario_id", usuario.id)
            .putString("nome", usuario.nome).apply()
    }

    fun administrador(context: Context): Boolean = prefs(context).getBoolean("admin", false)
    fun usuarioId(context: Context): Long = prefs(context).getLong("usuario_id", 0L)
    fun nome(context: Context): String = prefs(context).getString("nome", "").orEmpty()
    fun ativa(context: Context): Boolean = administrador(context) || usuarioId(context) > 0
    fun sair(context: Context) { prefs(context).edit().clear().apply() }
}
