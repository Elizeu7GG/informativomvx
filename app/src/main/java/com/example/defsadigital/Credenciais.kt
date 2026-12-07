package com.example.defsadigital

import android.content.Context

/**
 * Credenciais de acesso do MVP.
 *
 * O e-mail e fixo; a senha pode ser alterada pelo colaborador a qualquer
 * momento (menu lateral "Alterar senha") e fica salva no aparelho.
 * Premissa registrada em PLANO_E_ESTADO.md: texto simples enquanto o app e
 * offline/MVP; futuro: hash da senha + autenticacao real.
 */
object Credenciais {

    const val EMAIL = "seguranca@mvx.com"
    const val SENHA_PADRAO = "admin"

    private const val PREFS = "acesso"
    private const val CHAVE_SENHA = "senha"

    fun senha(context: Context): String =
        prefs(context).getString(CHAVE_SENHA, SENHA_PADRAO) ?: SENHA_PADRAO

    fun alterar(context: Context, novaSenha: String) {
        prefs(context).edit().putString(CHAVE_SENHA, novaSenha).apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}