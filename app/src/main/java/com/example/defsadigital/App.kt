package com.example.defsadigital

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

/**
 * O desenho do app e claro (fundos claros + texto escuro). O tema e DayNight,
 * entao com o celular em modo escuro os textos viravam brancos sobre fundo
 * claro (ilegivel). Forcar MODE_NIGHT_NO mantem o visual projetado em
 * qualquer aparelho. Decisao registrada em PLANO_E_ESTADO.md secao 2.8.
 */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
    }
}
