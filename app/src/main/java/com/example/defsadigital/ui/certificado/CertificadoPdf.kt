package com.example.defsadigital.ui.certificado

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.defsadigital.R
import com.example.defsadigital.trilha.Certificado
import com.example.defsadigital.trilha.Cpf
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Gera o certificado em PDF A4 paisagem (842 x 595 pontos) e o disponibiliza
 * para compartilhamento via FileProvider. Sem assinatura digital nesta versao.
 */
object CertificadoPdf {

    private const val LARGURA = 842
    private const val ALTURA = 595
    private const val MARGEM = 28f

    private val dourado = Color.rgb(184, 134, 11)
    private val azul = Color.rgb(13, 71, 161)
    private val textoEscuro = Color.rgb(27, 42, 65)
    private val cinza = Color.rgb(85, 95, 110)

    fun gerar(context: Context, certificado: Certificado, email: String, temas: List<String>): Uri {
        val documento = PdfDocument()
        try {
            val pagina = documento.startPage(
                PdfDocument.PageInfo.Builder(LARGURA, ALTURA, 1).create()
            )
            desenhar(pagina.canvas, certificado, email, temas.size)
            documento.finishPage(pagina)

            val verso = documento.startPage(
                PdfDocument.PageInfo.Builder(LARGURA, ALTURA, 2).create()
            )
            desenharVerso(verso.canvas, certificado, temas)
            documento.finishPage(verso)

            val diretorio = File(context.cacheDir, "certificados").apply { mkdirs() }
            val codigoSeguro = certificado.codigo.replace(Regex("[^A-Za-z0-9-]"), "-")
            val arquivo = File(diretorio, "certificado-$codigoSeguro.pdf")
            FileOutputStream(arquivo).use { documento.writeTo(it) }

            return FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                arquivo
            )
        } finally {
            documento.close()
        }
    }

    fun compartilhar(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                context.getString(R.string.certificado_trilha)
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            intent,
            context.getString(R.string.certificado_compartilhar_titulo)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun desenhar(canvas: Canvas, certificado: Certificado, email: String, quantidadeTemas: Int) {
        canvas.drawColor(Color.WHITE)

        val borda = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = dourado
        }
        borda.strokeWidth = 6f
        canvas.drawRect(18f, 18f, LARGURA - 18f, ALTURA - 18f, borda)
        borda.strokeWidth = 1.5f
        canvas.drawRect(MARGEM, MARGEM, LARGURA - MARGEM, ALTURA - MARGEM, borda)

        val sans = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)

        val marca = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 30f
            color = azul
            letterSpacing = 0.18f
        }
        centralizar(canvas, "MUNDIVOX", 78f, marca)

        val area = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sans
            textSize = 11f
            color = cinza
        }
        centralizar(canvas, "SEGURANÇA DA INFORMAÇÃO", 96f, area)

        val titulo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 18f
            color = textoEscuro
        }
        centralizar(canvas, "CERTIFICADO DE CONCLUSÃO — APTO", 132f, titulo)

        val introdutorio = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sans
            textSize = 12f
            color = cinza
        }
        centralizar(canvas, "Certificamos que", 160f, introdutorio)

        val nome = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifBold
            textSize = 26f
            color = textoEscuro
        }
        val nomeExibido = certificado.nome.ifBlank { "Colaborador(a)" }
        while (nome.measureText(nomeExibido) > 620f && nome.textSize > 15f) {
            nome.textSize -= 1f
        }
        centralizar(canvas, nomeExibido, 198f, nome)

        val emailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sans
            textSize = 11f
            color = cinza
        }

        if (Cpf.apenasDigitos(certificado.cpf).isNotEmpty()) {
            centralizar(
                canvas,
                "CPF: ${Cpf.formatar(certificado.cpf)}",
                216f,
                emailPaint
            )
        }

        val corpo = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sans
            textSize = 12f
            color = textoEscuro
        }
        desenharParagrafoCentralizado(
            canvas = canvas,
            texto = "Certificamos que o(a) colaborador(a) concluiu a trilha com aproveitamento mínimo de 70%.",
            topo = 254f,
            largura = 620,
            paint = corpo
        )

        val detalhes = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sans
            textSize = 11f
            color = textoEscuro
        }
        val detalhesNegrito = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            textSize = 11f
            color = textoEscuro
        }
        val esquerda = 150f
        var y = 318f
        canvas.drawText("Trilha de Integração e Reintegração em Segurança da Informação", esquerda, y, detalhesNegrito)
        y += 18f
        val carga = "Carga: $quantidadeTemas temas / ${certificado.totalQuestoes} questões"
        canvas.drawText(carga, esquerda, y, detalhes)
        y += 18f
        canvas.drawText(
            "Aproveitamento: ${certificado.acertos}/${certificado.totalQuestoes} " +
                "(${formatarPercentual(certificado.percentual)}%)",
            esquerda,
            y,
            detalhesNegrito
        )
        y += 18f
        canvas.drawText("Emitido em: ${formatarData(certificado.emitidoEm)}", esquerda, y, detalhes)
        y += 18f
        canvas.drawText("Código: ${certificado.codigo}", esquerda, y, detalhes)
        y += 18f
        if (email.isNotBlank()) canvas.drawText("E-mail: $email", esquerda, y, detalhes)

        val rodape = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sans
            textSize = 9f
            color = cinza
        }
        centralizar(
            canvas,
            "Código de conferência interna. Este certificado não substitui documentação oficial.",
            540f,
            rodape
        )
    }

    private fun desenharVerso(canvas: Canvas, certificado: Certificado, temas: List<String>) {
        canvas.drawColor(Color.WHITE)
        val borda = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            color = dourado
        }
        canvas.drawRect(MARGEM, MARGEM, LARGURA - MARGEM, ALTURA - MARGEM, borda)

        val titulo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 20f
            color = azul
        }
        centralizar(canvas, "CONTEÚDO ESTUDADO", 76f, titulo)

        val texto = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 12f
            color = textoEscuro
        }
        val lista = temas.mapIndexed { index, tema -> "${index + 1}. $tema" }.joinToString("\n")
        val layout = StaticLayout.Builder.obtain(lista, 0, lista.length, texto, 690)
            .setLineSpacing(5f, 1f)
            .build()
        canvas.save()
        canvas.translate(76f, 112f)
        layout.draw(canvas)
        canvas.restore()

        val rodape = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 10f
            color = cinza
        }
        centralizar(canvas, "Certificado ${certificado.codigo}", 552f, rodape)
    }

    private fun centralizar(canvas: Canvas, texto: String, y: Float, paint: Paint) {
        val x = (LARGURA - paint.measureText(texto)) / 2f
        canvas.drawText(texto, x, y, paint)
    }

    private fun desenharParagrafoCentralizado(
        canvas: Canvas,
        texto: String,
        topo: Float,
        largura: Int,
        paint: TextPaint
    ) {
        val layout = StaticLayout.Builder
            .obtain(texto, 0, texto.length, paint, largura)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(2f, 1f)
            .build()
        canvas.save()
        canvas.translate((LARGURA - largura) / 2f, topo)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun formatarData(iso: String): String = try {
        val entrada = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val saida = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
        val data = entrada.parse(iso)
        if (data != null) saida.format(data) else iso
    } catch (e: Exception) {
        iso
    }

    private fun formatarPercentual(valor: Double): String =
        String.format(Locale("pt", "BR"), "%.1f", valor)
}
