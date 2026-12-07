package com.example.defsadigital.db

import android.content.Context
import com.example.defsadigital.Credenciais
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Acesso a tabela `senhas`. A senha nunca e gravada em texto simples:
 * somente o valor de [HashSenha].
 *
 * Inicializacao (uma vez, sob demanda):
 * 1. Se o SharedPreferences antigo (`acesso.xml`, MVP anterior) ainda tem senha
 *    em texto simples, ela vira hash no banco e o valor antigo e apagado.
 * 2. Se nao existe linha para o e-mail, semeia a senha padrao ja com hash.
 */
class SenhasRepository(context: Context) {

    private val db = MvxDb.instance(context)
    private val appContext = context.applicationContext

    fun confere(email: String, senhaDigitada: String): Boolean {
        garantirInicializado(email)
        val hash = lerHash(email) ?: return false
        return HashSenha.confere(senhaDigitada, hash)
    }

    fun alterar(email: String, novaSenha: String) {
        garantirInicializado(email)
        gravarHash(email, HashSenha.gerar(novaSenha))
    }

    private fun garantirInicializado(email: String) {
        // 1) Migração da senha em texto simples do MVP anterior.
        val prefsAntigas = appContext.getSharedPreferences("acesso", Context.MODE_PRIVATE)
        val senhaAntiga = prefsAntigas.getString("senha", null)
        if (senhaAntiga != null) {
            gravarHash(email, HashSenha.gerar(senhaAntiga))
            prefsAntigas.edit().remove("senha").apply()
            return
        }
        // 2) Semente: senha padrao com hash.
        if (lerHash(email) == null) {
            gravarHash(email, HashSenha.gerar(Credenciais.SENHA_PADRAO))
        }
    }

    private fun lerHash(email: String): String? =
        db.readableDatabase.rawQuery(
            "SELECT hash FROM senhas WHERE email = ?",
            arrayOf(email)
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }

    private fun gravarHash(email: String, hash: String) {
        val agora = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val valores = android.content.ContentValues().apply {
            put("hash", hash)
            put("atualizada_em", agora)
        }
        val db = this.db.writableDatabase
        // UPDATE/INSERT em vez de UPSERT: compativel com o SQLite do minSdk 24.
        val atualizado = db.update("senhas", valores, "email = ?", arrayOf(email))
        if (atualizado == 0) {
            db.insert("senhas", null, valores.apply { put("email", email) })
        }
    }
}