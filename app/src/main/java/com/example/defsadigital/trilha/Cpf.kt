package com.example.defsadigital.trilha

/**
 * Regras de CPF (somente digitos, validacao dos dois digitos verificadores).
 *
 * Fica no pacote `trilha` e nao depende de Android para poder ser testado em JVM.
 * O CPF e usado apenas para identificar o colaborador no certificado local.
 */
object Cpf {

    /** Remove tudo que nao for digito. */
    fun apenasDigitos(valor: String?): String =
        valor.orEmpty().filter { it.isDigit() }

    /**
     * Valida um CPF com ou sem mascara.
     * Rejeita tamanho diferente de 11, sequencias repetidas (000..., 111...) e
     * digitos verificadores incorretos.
     */
    fun valido(valor: String?): Boolean {
        val digitos = apenasDigitos(valor)
        if (digitos.length != 11) return false
        if (digitos.all { it == digitos[0] }) return false

        val numeros = digitos.map { it - '0' }
        val primeiro = calcularDigito(numeros, 9)
        if (primeiro != numeros[9]) return false
        val segundo = calcularDigito(numeros, 10)
        return segundo == numeros[10]
    }

    /** Formata para 000.000.000-00 (tolera entrada parcial durante a digitacao). */
    fun formatar(valor: String?): String {
        val d = apenasDigitos(valor).take(11)
        if (d.isEmpty()) return ""
        val builder = StringBuilder()
        builder.append(d.substring(0, minOf(3, d.length)))
        if (d.length > 3) {
            builder.append('.').append(d.substring(3, minOf(6, d.length)))
        }
        if (d.length > 6) {
            builder.append('.').append(d.substring(6, minOf(9, d.length)))
        }
        if (d.length > 9) {
            builder.append('-').append(d.substring(9))
        }
        return builder.toString()
    }

    /**
     * Peso do digito verificador: para os 9 primeiros digitos os pesos vao de 10 a 2;
     * para os 10 primeiros, de 11 a 2.
     */
    private fun calcularDigito(digitos: List<Int>, quantidade: Int): Int {
        var soma = 0
        for (i in 0 until quantidade) {
            soma += digitos[i] * (quantidade + 1 - i)
        }
        val resto = soma % 11
        return if (resto < 2) 0 else 11 - resto
    }
}
