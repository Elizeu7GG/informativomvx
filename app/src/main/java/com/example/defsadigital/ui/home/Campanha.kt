package com.example.defsadigital.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.defsadigital.R

enum class Campanha(
    @DrawableRes val imagem: Int,
    @StringRes val titulo: Int,
    @StringRes val texto: Int
) {
    SETEMBRO_AMARELO(
        R.drawable.banner_setembro_amarelo_1200x150,
        R.string.campanha_setembro_amarelo_titulo,
        R.string.campanha_setembro_amarelo_texto
    ),
    OUTUBRO_ROSA(
        R.drawable.banner_outubro_rosa_1200x150,
        R.string.campanha_outubro_rosa_titulo,
        R.string.campanha_outubro_rosa_texto
    ),
    NOVEMBRO_AZUL(
        R.drawable.banner_novembro_azul_1200x150,
        R.string.campanha_novembro_azul_titulo,
        R.string.campanha_novembro_azul_texto
    ),
    BLACK_FRIDAY(
        R.drawable.banner_black_friday_1200x150,
        R.string.campanha_black_friday_titulo,
        R.string.campanha_black_friday_texto
    ),
    FELIZ_NATAL(
        R.drawable.banner_feliz_natal_1200x150,
        R.string.campanha_feliz_natal_titulo,
        R.string.campanha_feliz_natal_texto
    ),
    FELIZ_ANO_NOVO(
        R.drawable.banner_feliz_ano_novo_1200x150,
        R.string.campanha_feliz_ano_novo_titulo,
        R.string.campanha_feliz_ano_novo_texto
    )
}
