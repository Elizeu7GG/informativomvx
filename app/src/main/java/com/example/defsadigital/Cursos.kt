package com.example.defsadigital

import android.content.Context
import android.content.SharedPreferences

object Cursos {
    val destinos = linkedMapOf(
        R.id.nav_social to "engenharia_social",
        R.id.nav_pua to "pua",
        R.id.nav_lgpd_corp to "lgpd_corp",
        R.id.nav_dados_corp to "dados_corp",
        R.id.nav_triade_seguranca to "triade_seguranca",
        R.id.nav_lei_12737 to "lei_12737",
        R.id.nav_iso_27000 to "iso_27000",
        R.id.nav_ameacas_corp to "ameacas_corp",
        R.id.nav_malware_corp to "malware_corp",
        R.id.nav_email_corp to "email_corp",
        R.id.nav_senhas_corp to "senhas_corp",
        R.id.nav_redes_corp to "redes_corp",
        R.id.nav_byod_corp to "byod_corp",
        R.id.nav_seguranca_fisica to "seguranca_fisica",
        R.id.nav_backup_corp to "backup_corp",
        R.id.nav_incidentes to "incidentes"
    )

    fun concluido(context: Context, chave: String): Boolean =
        progresso(context).getBoolean(chave, false)

    fun concluir(context: Context, chave: String) {
        progresso(context).edit()
            .putBoolean(chave, true)
            .apply()
    }

    fun progresso(context: Context): SharedPreferences =
        context.getSharedPreferences("cursos", Context.MODE_PRIVATE)
}
