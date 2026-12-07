package com.example.defsadigital.ui.trilha

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface

/**
 * Ponte entre o leitor do gibi (assets/gibi/leitor.js) e a [TrilhaFragment].
 *
 * O JavaScript chama estes metodos quando o colaborador esta pronto, responde
 * ao exercicio do Pix ou pede para ver o resultado da trilha. O Kotlin devolve
 * o estado da questao via `evaluateJavascript("trilhaGibiEstado(...)")`.
 *
 * Os callbacks do WebView rodam em thread propria; tudo e repostado para a
 * main thread antes de chegar nos lambdas.
 */
class GibiTrilhaBridge(
    private val aoEstarPronto: () -> Unit,
    private val aoResponder: (String) -> Unit,
    private val aoConcluir: () -> Unit
) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun pronto() {
        main.post { aoEstarPronto() }
    }

    @JavascriptInterface
    fun responder(valor: String) {
        main.post { aoResponder(valor) }
    }

    @JavascriptInterface
    fun concluir() {
        main.post { aoConcluir() }
    }
}