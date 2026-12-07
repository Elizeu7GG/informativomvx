package com.example.defsadigital

import android.content.Context
import com.example.defsadigital.db.SenhasRepository

/**
 * Credenciais de acesso do MVP.
 *
 * O e-mail e fixo; a senha pode ser alterada pelo colaborador a qualquer
 * momento (menu lateral "Alterar senha") e fica salva no banco local
 * (`mvx.db`, tabela `senhas`) **apenas em hash** — ver PLANO_E_ESTADO.md
 * secao 2.4. A senha padrao continua `admin`.
 */
object Credenciais {

    const val EMAIL = "seguranca@mvx.com"
    const val SENHA_PADRAO = "admin"

    /** Confere a senha digitada contra o hash gravado no banco. */
    fun confere(context: Context, senhaDigitada: String): Boolean =
        SenhasRepository(context).confere(EMAIL, senhaDigitada)

    /** Grava a nova senha (já com hash) no banco. */
    fun alterar(context: Context, novaSenha: String) {
        SenhasRepository(context).alterar(EMAIL, novaSenha)
    }
}