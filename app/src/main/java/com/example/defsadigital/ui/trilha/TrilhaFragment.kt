package com.example.defsadigital.ui.trilha

import android.annotation.SuppressLint
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.Html
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import androidx.webkit.WebViewAssetLoader
import com.bumptech.glide.Glide
import com.example.defsadigital.ContentRepository
import com.example.defsadigital.R
import com.example.defsadigital.Sessao
import com.example.defsadigital.VideoActivity
import com.example.defsadigital.databinding.CardQuestaoTrilhaBinding
import com.example.defsadigital.databinding.FragmentTrilhaBinding
import com.example.defsadigital.db.CertificadosRepository
import com.example.defsadigital.trilha.Certificado
import com.example.defsadigital.trilha.Cpf
import com.example.defsadigital.trilha.ProgressoTrilha
import com.example.defsadigital.trilha.ProgressoTrilhaRepository
import com.example.defsadigital.trilha.QuestaoConfig
import com.example.defsadigital.trilha.QuestaoProgresso
import com.example.defsadigital.trilha.ResultadoTentativa
import com.example.defsadigital.trilha.TemaProgresso
import com.example.defsadigital.trilha.TrilhaConfig
import com.example.defsadigital.trilha.TrilhaEngine
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tela unica da trilha sequencial.
 *
 * A cada tema: texto do conteudo + duas questoes no fim. A primeira questao
 * libera a segunda; cada uma tem ate 4 tentativas. Depois da segunda, o tema
 * e concluido e o proximo abre automaticamente (com botao para quem nao quer
 * esperar). O tema final e o gibi: a historia abre em WebView e o exercicio
 * do Pix e validado pela mesma engine (ate 4 tentativas). Depois do ultimo
 * tema, a mesma tela mostra o resultado.
 */
class TrilhaFragment : Fragment() {

    private var _binding: FragmentTrilhaBinding? = null
    private val binding get() = _binding!!

    private var config: TrilhaConfig? = null
    private var estado: ProgressoTrilha? = null
    private var repositorio: ProgressoTrilhaRepository? = null

    private val handler = Handler(Looper.getMainLooper())
    private var autoAdvancePendente = false
    private var bloquearAutoAvanco = false
    private var mostrarResultado = false
    private var nomeDialogMostrado = false

    private var webGibi: WebView? = null
    private var gibiPronto = false

    private val ponteGibi = GibiTrilhaBridge(
        aoEstarPronto = {
            gibiPronto = true
            enviarEstadoGibi()
        },
        aoResponder = { registrarRespostaGibi(it) },
        aoConcluir = {
            val cfg = config
            val estadoAtual = estado
            if (cfg != null && estadoAtual != null &&
                TrilhaEngine.trilhaConcluida(estadoAtual, cfg)
            ) {
                mostrarResultado = true
                render()
            }
        }
    )

    companion object {
        /** Chave do tema final (gibi) em trilha_integracao.json e conteudo.json. */
        const val CHAVE_GIBI = "gibi"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTrilhaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        configurarVoltar()
        configurarAcoesFixas()

        ContentRepository.carregarDados(requireContext())
        val cfg = ContentRepository.getTrilhaConfig()
        if (cfg == null) {
            mostrarErroConfig()
            return
        }

        val repo = ProgressoTrilhaRepository(requireContext())
        repositorio = repo
        val carregado = repo.carregar(cfg, ProgressoTrilhaRepository.EMAIL_PADRAO)
        estado = carregado
        config = cfg.paraTemas(carregado.temasSelecionados)
        mostrarResultado = TrilhaEngine.trilhaConcluida(carregado, config!!)

        val colaborador = carregado.colaborador
        val identificado = !colaborador?.nome.isNullOrBlank() && Cpf.valido(colaborador?.cpf)
        if (!identificado) {
            mostrarBoasVindas()
            pedirIdentificacao()
        } else {
            render()
        }
    }

    override fun onResume() {
        super.onResume()
        if (autoAdvancePendente && !bloquearAutoAvanco) {
            agendarAutoAvanco()
        }
    }

    override fun onDestroyView() {
        handler.removeCallbacksAndMessages(null)
        webGibi?.destroy()
        webGibi = null
        gibiPronto = false
        super.onDestroyView()
        _binding = null
    }

    // ---------------------------------------------------------------------
    // Renderizacao
    // ---------------------------------------------------------------------

    private fun render() {
        val cfg = config ?: return
        val estadoAtual = estado ?: return
        handler.removeCallbacksAndMessages(null)
        autoAdvancePendente = false

        if (mostrarResultado && TrilhaEngine.trilhaConcluida(estadoAtual, cfg)) {
            esconderGibi()
            renderResultado(estadoAtual, cfg)
            return
        }

        val indiceTema = estadoAtual.temaAtual.coerceIn(0, cfg.ordem.lastIndex)
        val chave = cfg.ordem[indiceTema]

        if (chave == CHAVE_GIBI) {
            renderGibi()
            return
        }

        esconderGibi()
        val conteudo = ContentRepository.getConteudoPorChave(chave)
        val questoes = ContentRepository.getQuestoesConfiguradas(chave)

        if (conteudo == null || questoes.size < cfg.indicesDoTema(chave).size) {
            mostrarErro("Conteúdo ou questões indisponíveis para o tema '$chave'.")
            return
        }

        binding.cardErro.isVisible = false
        binding.cardResultado.isVisible = false
        binding.imageBanner.isVisible = true
        binding.textProgresso.isVisible = true
        binding.progressTrilha.isVisible = true
        binding.textTitulo.isVisible = true
        binding.textCorpo.isVisible = true
        binding.buttonIrQuestoes.isVisible = true
        binding.cardQuestao1.root.isVisible = true
        binding.cardQuestao2.root.isVisible = true
        binding.cardQuestao3.root.isVisible = false

        val concluidos = TrilhaEngine.temasConcluidos(estadoAtual, cfg)
        binding.textProgresso.text = getString(
            R.string.trilha_progresso_tema,
            indiceTema + 1,
            cfg.ordem.size,
            concluidos
        )
        binding.progressTrilha.max = cfg.ordem.size
        binding.progressTrilha.progress = concluidos
        binding.textTitulo.text = conteudo.titulo
        binding.textCorpo.text = Html.fromHtml(conteudo.texto, Html.FROM_HTML_MODE_LEGACY)
        carregarImagem(conteudo.chave_imagem)

        val tema = estadoAtual.tema(chave)
        val cards = listOf(binding.cardQuestao1, binding.cardQuestao2, binding.cardQuestao3)
        val totalQuestoes = cfg.indicesDoTema(chave).size
        cards.forEachIndexed { slot, card ->
            if (slot >= totalQuestoes) {
                card.root.isVisible = false
            } else {
                val progresso = progressoDaQuestao(tema, chave, slot)
                val anteriorEncerrada = slot == 0 ||
                    progressoDaQuestao(tema, chave, slot - 1).encerrada(cfg.tentativasPorQuestao)
                renderQuestao(
                    slot, card, questoes[slot], progresso,
                    bloqueada = !anteriorEncerrada,
                    encerrada = progresso.encerrada(cfg.tentativasPorQuestao),
                    totalQuestoes = totalQuestoes
                )
            }
        }

        binding.cardConclusao.isVisible = tema.concluido
        if (tema.concluido) {
            binding.textResumoTema.text = getString(
                R.string.trilha_tema_resumo,
                tema.questoes.count { it.acertou },
                cfg.indicesDoTema(chave).size
            )
            binding.buttonProximoTema.text = getString(
                if (ehUltimoTema()) R.string.trilha_ver_resultado else R.string.trilha_abrir_proximo
            )
            agendarAutoAvanco()
        }
    }

    // ---------------------------------------------------------------------
    // Tema final: o gibi em WebView, validado pela engine da trilha
    // ---------------------------------------------------------------------

    /** O gibi ocupa a tela inteira; o scroll de conteudo da trilha e escondido. */
    private fun renderGibi() {
        handler.removeCallbacksAndMessages(null)
        autoAdvancePendente = false
        binding.scrollTrilha.isVisible = false
        binding.webGibi.isVisible = true
        configurarGibiWebView()
        if (gibiPronto) enviarEstadoGibi()
    }

    private fun esconderGibi() {
        binding.scrollTrilha.isVisible = true
        binding.webGibi.isVisible = false
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configurarGibiWebView() {
        if (webGibi != null) return
        val web = binding.webGibi
        val arquivos = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(requireContext()))
            .build()

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            builtInZoomControls = true
            displayZoomControls = false
        }
        web.addJavascriptInterface(ponteGibi, "AndroidGibi")
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse {
                val uri = request.url
                if (uri.path?.startsWith("/assets/gibi/") == true) {
                    arquivos.shouldInterceptRequest(uri)?.let { return it }
                }
                return WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", emptyMap(), null)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean = true
        }
        web.loadUrl("https://appassets.androidplatform.net/assets/gibi/index.html")
        webGibi = web
    }

    /** Registra no estado da trilha a resposta ao exercicio do Pix feita no gibi. */
    private fun registrarRespostaGibi(valor: String) {
        val cfg = config ?: return
        val estadoAtual = estado ?: return
        val indiceTema = estadoAtual.temaAtual.coerceIn(0, cfg.ordem.lastIndex)
        if (cfg.ordem[indiceTema] != CHAVE_GIBI) return

        val opcao = mapOf("A" to 0, "B" to 1, "C" to 2)[valor] ?: return
        val questao = ContentRepository.getQuestoesConfiguradas(CHAVE_GIBI).getOrNull(0) ?: return
        val resultado = TrilhaEngine.registrarTentativa(
            estado = estadoAtual,
            config = cfg,
            temaChave = CHAVE_GIBI,
            slot = 0,
            opcaoSelecionada = opcao,
            respostaCorreta = questao.respostaCorreta
        )
        if (resultado.aplicada) {
            estado = resultado.estado
            repositorio?.salvar(resultado.estado)
        }
        enviarEstadoGibi()
    }

    /** Devolve ao gibi o estado da questao: encerrada, acertou ou revelacao. */
    private fun enviarEstadoGibi() {
        val web = webGibi ?: return
        if (!gibiPronto) return
        val cfg = config ?: return
        val estadoAtual = estado ?: return
        val questao = ContentRepository.getQuestoesConfiguradas(CHAVE_GIBI).getOrNull(0) ?: return
        val progresso = estadoAtual.tema(CHAVE_GIBI).questoes
            .find { it.indice == 0 } ?: QuestaoProgresso()
        val encerrada = progresso.encerrada(cfg.tentativasPorQuestao)
        val letra = listOf("A", "B", "C").getOrNull(questao.respostaCorreta).orEmpty()
        val json = "{\"encerrada\":$encerrada," +
            "\"acertou\":${progresso.acertou}," +
            "\"revelar\":${encerrada && !progresso.acertou}," +
            "\"correta\":\"$letra\"}"
        web.evaluateJavascript("window.trilhaGibiEstado && trilhaGibiEstado($json)", null)
    }

    private fun renderQuestao(
        slot: Int,
        card: CardQuestaoTrilhaBinding,
        questao: QuestaoConfig,
        progresso: QuestaoProgresso,
        bloqueada: Boolean,
        encerrada: Boolean,
        totalQuestoes: Int
    ) {
        val limite = config?.tentativasPorQuestao ?: 4
        card.root.isVisible = true
        card.root.alpha = if (bloqueada) 0.55f else 1f
        card.textQuestaoTitulo.text = getString(R.string.trilha_questao_titulo, slot + 1, totalQuestoes)

        card.textTentativa.text = when {
            bloqueada -> getString(R.string.trilha_aguardando)
            encerrada && progresso.acertou ->
                getString(R.string.trilha_acerto_tentativa, progresso.tentativas, limite)
            encerrada ->
                getString(R.string.trilha_encerrada_tentativas, progresso.tentativas)
            else ->
                getString(R.string.trilha_tentativa, progresso.tentativas + 1, limite)
        }

        card.textPergunta.text = questao.pergunta
        card.textAvisoBloqueio.isVisible = bloqueada
        card.radioOpcoes.removeAllViews()

        questao.opcoes.forEachIndexed { index, texto ->
            val radio = RadioButton(requireContext()).apply {
                id = View.generateViewId()
                text = if (encerrada && index == questao.respostaCorreta) {
                    getString(R.string.trilha_opcao_correta, texto)
                } else {
                    texto
                }
                isEnabled = !bloqueada && !encerrada
                setPadding(0, dp(8), 0, dp(8))
            }
            card.radioOpcoes.addView(
                radio,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        card.radioOpcoes.isEnabled = !bloqueada && !encerrada

        if (encerrada) {
            val base = if (progresso.acertou) {
                getString(R.string.trilha_correto)
            } else {
                getString(R.string.trilha_encerrada_sem_acerto)
            }
            card.textFeedback.text = juntarFeedback(base, questao)
            card.textFeedback.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (progresso.acertou) R.color.quiz_correct_color else R.color.quiz_incorrect_color
                )
            )
            card.textFeedback.isVisible = true
            card.textRespostaCorreta.isVisible = !progresso.acertou
            if (!progresso.acertou) {
                card.textRespostaCorreta.text = getString(
                    R.string.trilha_resposta_correta,
                    questao.opcoes.getOrNull(questao.respostaCorreta).orEmpty()
                )
            }
        } else {
            card.textFeedback.text = ""
            card.textFeedback.isVisible = false
            card.textRespostaCorreta.isVisible = false
            card.textRespostaCorreta.text = ""
        }

        card.buttonAcao.isEnabled = !bloqueada
        card.buttonAcao.text = when {
            bloqueada -> getString(R.string.trilha_responder)
            encerrada && slot < totalQuestoes - 1 -> getString(R.string.trilha_proxima_questao)
            encerrada -> getString(
                if (ehUltimoTema()) R.string.trilha_ver_resultado else R.string.trilha_ver_conclusao
            )
            else -> getString(R.string.trilha_responder)
        }
        card.buttonAcao.setOnClickListener {
            when {
                bloqueada -> Unit
                encerrada && slot < totalQuestoes - 1 -> rolarParaQuestao(slot + 1)
                encerrada -> mostrarConclusao()
                else -> processarResposta(slot, card, questao)
            }
        }
    }

    private fun renderResultado(estadoAtual: ProgressoTrilha, cfg: TrilhaConfig) {
        handler.removeCallbacksAndMessages(null)
        autoAdvancePendente = false
        mostrarResultado = true

        val resultado = TrilhaEngine.resultado(estadoAtual, cfg)
        binding.cardErro.isVisible = false
        binding.cardQuestao1.root.isVisible = false
        binding.cardQuestao2.root.isVisible = false
        binding.cardQuestao3.root.isVisible = false
        binding.cardConclusao.isVisible = false
        binding.cardResultado.isVisible = true
        binding.imageBanner.isVisible = false
        binding.buttonIrQuestoes.isVisible = false
        binding.textProgresso.isVisible = true
        binding.progressTrilha.isVisible = true
        binding.textTitulo.isVisible = true
        binding.textCorpo.isVisible = true

        binding.textProgresso.text = getString(
            R.string.trilha_progresso,
            cfg.ordem.size,
            cfg.ordem.size
        )
        binding.progressTrilha.max = cfg.ordem.size
        binding.progressTrilha.progress = cfg.ordem.size
        binding.textTitulo.text = getString(R.string.trilha_resultado_titulo)
        binding.textCorpo.text = getString(R.string.trilha_resultado_resumo, cfg.ordem.size)

        binding.textResultadoNota.text = getString(
            R.string.trilha_resultado_nota,
            resultado.acertos,
            resultado.total,
            formatarPercentual(resultado.percentual)
        )
        binding.textResultadoStatus.text = getString(
            if (resultado.aprovado) R.string.trilha_apto else R.string.trilha_nao_apto
        )
        binding.textResultadoStatus.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (resultado.aprovado) R.color.curso_concluido_verde else R.color.quiz_incorrect_color
            )
        )
        binding.textResultadoMensagem.text = getString(
            if (resultado.aprovado) {
                R.string.trilha_resultado_apto
            } else {
                R.string.trilha_resultado_reprovado
            },
            if (resultado.aprovado) cfg.percentualAprovacao else resultado.minimoAcertos
        )

        binding.buttonCertificado.isVisible = resultado.aprovado
        binding.buttonVideo.isVisible = true
        binding.buttonCertificado.text = getString(
            if (estadoAtual.certificado != null && estadoAtual.certificadoDaTentativa) {
                R.string.trilha_abrir_certificado
            } else {
                R.string.trilha_emitir_certificado
            }
        )
        binding.buttonRefazer.isVisible = !resultado.aprovado

        binding.scrollTrilha.post {
            binding.scrollTrilha.smoothScrollTo(0, binding.cardResultado.top)
        }
    }

    private fun mostrarErroConfig() {
        mostrarErro(
            getString(
                R.string.trilha_erro_detalhe,
                ContentRepository.getTrilhaConfigErro().orEmpty()
            )
        )
    }

    private fun mostrarErro(detalhe: String) {
        handler.removeCallbacksAndMessages(null)
        autoAdvancePendente = false
        esconderGibi()
        binding.cardErro.isVisible = true
        binding.textErroDetalhe.text = detalhe
        binding.imageBanner.isVisible = false
        binding.buttonIrQuestoes.isVisible = false
        binding.textProgresso.isVisible = false
        binding.progressTrilha.isVisible = false
        binding.textTitulo.isVisible = false
        binding.textCorpo.isVisible = false
        binding.cardQuestao1.root.isVisible = false
        binding.cardQuestao2.root.isVisible = false
        binding.cardQuestao3.root.isVisible = false
        binding.cardConclusao.isVisible = false
        binding.cardResultado.isVisible = false
    }

    // ---------------------------------------------------------------------
    // Acoes
    // ---------------------------------------------------------------------

    private fun processarResposta(
        slot: Int,
        card: CardQuestaoTrilhaBinding,
        questao: QuestaoConfig
    ) {
        val cfg = config ?: return
        val estadoAtual = estado ?: return
        val opcao = opcaoSelecionada(card.radioOpcoes)
        if (opcao == null) {
            card.textFeedback.text = getString(R.string.trilha_selecionar)
            card.textFeedback.setTextColor(
                ContextCompat.getColor(requireContext(), R.color.quiz_incorrect_color)
            )
            card.textFeedback.isVisible = true
            return
        }

        val temaChave = cfg.ordem[estadoAtual.temaAtual]
        val resultado = TrilhaEngine.registrarTentativa(
            estado = estadoAtual,
            config = cfg,
            temaChave = temaChave,
            slot = slot,
            opcaoSelecionada = opcao,
            respostaCorreta = questao.respostaCorreta
        )
        if (!resultado.aplicada) return

        estado = resultado.estado
        repositorio?.salvar(resultado.estado)
        bloquearAutoAvanco = resultado.revelarResposta
        render()
        aplicarFeedback(slot, questao, resultado)
    }

    private fun aplicarFeedback(
        slot: Int,
        questao: QuestaoConfig,
        resultado: ResultadoTentativa
    ) {
        val card = cardDoSlot(slot)
        val base = if (resultado.acertou) {
            getString(R.string.trilha_correto)
        } else {
            getString(R.string.trilha_incorreto, resultado.tentativas, resultado.limite)
        }
        card.textFeedback.text = juntarFeedback(base, questao)
        card.textFeedback.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (resultado.acertou) R.color.quiz_correct_color else R.color.quiz_incorrect_color
            )
        )
        card.textFeedback.isVisible = true

        if (resultado.revelarResposta) {
            card.textRespostaCorreta.isVisible = true
            card.textRespostaCorreta.text = getString(
                R.string.trilha_resposta_correta,
                questao.opcoes.getOrNull(questao.respostaCorreta).orEmpty()
            )
        }

        val cfg = config ?: return
        val estadoAtual = estado ?: return
        val chave = cfg.ordem[estadoAtual.temaAtual]
        val ultimoSlot = cfg.indicesDoTema(chave).lastIndex
        card.buttonAcao.text = when {
            resultado.podeTentarNovamente -> getString(R.string.trilha_tentar_novamente)
            slot < ultimoSlot -> getString(R.string.trilha_proxima_questao)
            else -> getString(
                if (ehUltimoTema()) R.string.trilha_ver_resultado else R.string.trilha_ver_conclusao
            )
        }
        card.buttonAcao.isEnabled = true

        if (resultado.acertou && slot == ultimoSlot) {
            rolarParaConclusao()
        }
    }

    private fun mostrarConclusao() {
        bloquearAutoAvanco = false
        if (ehUltimoTema() && TrilhaEngine.trilhaConcluida(estado ?: return, config ?: return)) {
            mostrarResultado = true
            render()
            return
        }
        render()
        rolarParaConclusao()
    }

    private fun abrirProximoTema() {
        handler.removeCallbacksAndMessages(null)
        autoAdvancePendente = false
        val cfg = config ?: return
        var estadoAtual = estado ?: return

        if (TrilhaEngine.trilhaConcluida(estadoAtual, cfg)) {
            mostrarResultado = true
            render()
            binding.scrollTrilha.smoothScrollTo(0, 0)
            return
        }

        estadoAtual = TrilhaEngine.avancarTema(estadoAtual, cfg)
        estado = estadoAtual
        repositorio?.salvar(estadoAtual)
        bloquearAutoAvanco = false
        render()
        binding.scrollTrilha.smoothScrollTo(0, 0)
    }

    private fun abrirVideo() {
        startActivity(Intent(requireContext(), VideoActivity::class.java))
    }

    private fun emitirCertificado() {
        val cfg = config ?: return
        val estadoAtual = estado ?: return
        val resultado = TrilhaEngine.resultado(estadoAtual, cfg)
        if (!resultado.aprovado) return

        if (estadoAtual.certificado != null && estadoAtual.certificadoDaTentativa) {
            findNavController().navigate(R.id.nav_certificado)
            return
        }

        val nome = estadoAtual.colaborador?.nome?.takeIf { it.isNotBlank() }
            ?: estadoAtual.colaborador?.email?.takeIf { it.isNotBlank() }
            ?: ProgressoTrilhaRepository.EMAIL_PADRAO
        val cpf = estadoAtual.colaborador?.cpf.orEmpty()
        val dataIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val novo = TrilhaEngine.criarCertificado(
            estado = estadoAtual,
            config = cfg,
            nome = nome,
            codigo = gerarCodigoCertificado(),
            dataIso = dataIso,
            cpf = cpf,
            temas = cfg.ordem.map { chave ->
                ContentRepository.getConteudoPorChave(chave)?.titulo ?: chave
            }
        )
        estado = novo
        repositorio?.salvarSincrono(novo)
        registrarCertificadoNoBanco(novo)
        findNavController().navigate(R.id.nav_certificado)
    }

    /**
     * Registra o certificado emitido no banco local (tabela
     * `certificados_emitidos`): apenas codigo, nome, data e temas abordados.
     */
    private fun registrarCertificadoNoBanco(estado: ProgressoTrilha) {
        val certificado = estado.certificado ?: return
        val cfg = config ?: return
        val temas = cfg.ordem.mapNotNull { chave ->
            ContentRepository.getConteudoPorChave(chave)?.titulo
        }.joinToString("; ")
        CertificadosRepository(requireContext()).registrar(
            codigo = certificado.codigo,
            nome = certificado.nome,
            data = certificado.emitidoEm,
            temas = temas
        )
    }

    private fun confirmarRefazer() {
        val cfg = config ?: return
        val estadoAtual = estado ?: return
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.trilha_reiniciar_titulo)
            .setMessage(R.string.trilha_reiniciar_mensagem)
            .setPositiveButton(R.string.trilha_reiniciar) { _, _ ->
                estado = repositorio?.resetar(estadoAtual, cfg)
                    ?: TrilhaEngine.reiniciar(estadoAtual, cfg)
                irParaInicio()
            }
            .setNegativeButton(R.string.trilha_cancelar, null)
            .show()
    }

    private fun irParaInicio() {
        handler.removeCallbacksAndMessages(null)
        estado?.let { repositorio?.salvarSincrono(it) }
        val nav = findNavController()
        if (!nav.popBackStack(R.id.nav_inicio, false)) {
            nav.navigate(R.id.nav_inicio)
        }
    }

    // ---------------------------------------------------------------------
    // Nome do colaborador e navegacao de saida
    // ---------------------------------------------------------------------

    /**
     * A trilha so comeca com nome completo e CPF valido. O CPF e obrigatorio
     * porque sai impresso no certificado.
     */
    private fun pedirIdentificacao() {
        if (nomeDialogMostrado) return
        nomeDialogMostrado = true

        val colaborador = estado?.colaborador

        val inputNome = EditText(requireContext()).apply {
            hint = getString(R.string.trilha_nome_dica)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            setText(colaborador?.nome.orEmpty())
            isEnabled = Sessao.administrador(requireContext())
            setSelection(text.length)
        }

        val inputCpf = EditText(requireContext()).apply {
            hint = getString(R.string.trilha_cpf_dica)
            inputType = InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(InputFilter.LengthFilter(14))
            setText(Cpf.formatar(colaborador?.cpf))
            setSelection(text.length)
            addTextChangedListener(object : TextWatcher {
                private var atualizando = false
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    if (atualizando) return
                    val atual = s?.toString().orEmpty()
                    val formatado = Cpf.formatar(atual)
                    if (formatado != atual) {
                        atualizando = true
                        setText(formatado)
                        setSelection(formatado.length)
                        atualizando = false
                    }
                }
            })
        }

        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            val lateral = dp(20)
            setPadding(lateral, dp(8), lateral, 0)
            addView(
                inputNome,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
            addView(
                inputCpf,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.trilha_nome_titulo)
            .setMessage(R.string.trilha_nome_mensagem)
            .setView(container)
            .setCancelable(false)
            .setPositiveButton(R.string.trilha_salvar, null)
            .setNegativeButton(R.string.trilha_cancelar) { _, _ -> irParaInicio() }
            .create()

        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val nome = inputNome.text.toString().trim()
                val cpf = inputCpf.text.toString()
                when {
                    nome.isBlank() -> {
                        inputNome.error = getString(R.string.trilha_nome_obrigatorio)
                        inputNome.requestFocus()
                    }
                    Cpf.apenasDigitos(cpf).isEmpty() -> {
                        inputCpf.error = getString(R.string.trilha_cpf_obrigatorio)
                        inputCpf.requestFocus()
                    }
                    !Cpf.valido(cpf) -> {
                        inputCpf.error = getString(R.string.trilha_cpf_invalido)
                        inputCpf.requestFocus()
                    }
                    else -> {
                        estado = repositorio?.atualizarColaborador(
                            estado ?: return@setOnClickListener,
                            nome,
                            cpf
                        )
                        dialog.dismiss()
                        render()
                    }
                }
            }
        }
        dialog.show()
    }

    /** Tela neutra enquanto o colaborador ainda nao informou nome e CPF. */
    private fun mostrarBoasVindas() {
        val cfg = config ?: return
        esconderGibi()
        binding.cardErro.isVisible = false
        binding.cardResultado.isVisible = false
        binding.cardConclusao.isVisible = false
        binding.cardQuestao1.root.isVisible = false
        binding.cardQuestao2.root.isVisible = false
        binding.cardQuestao3.root.isVisible = false
        binding.buttonIrQuestoes.isVisible = false
        binding.imageBanner.isVisible = true
        binding.textProgresso.isVisible = true
        binding.progressTrilha.isVisible = true
        binding.textTitulo.isVisible = true
        binding.textCorpo.isVisible = true

        binding.textProgresso.text = getString(R.string.trilha_progresso, 0, cfg.ordem.size)
        binding.progressTrilha.max = cfg.ordem.size
        binding.progressTrilha.progress = 0
        binding.textTitulo.text = getString(R.string.trilha_titulo)
        binding.textCorpo.text = getString(R.string.trilha_boas_vindas)

        val primeiroTema = cfg.ordem.firstOrNull()
        val imagem = primeiroTema
            ?.let { ContentRepository.getConteudoPorChave(it)?.chave_imagem }
            .orEmpty()
        carregarImagem(imagem)
    }

    private fun configurarVoltar() {
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val cfg = config
                    val estadoAtual = estado
                    if (cfg == null || estadoAtual == null ||
                        TrilhaEngine.trilhaConcluida(estadoAtual, cfg)
                    ) {
                        irParaInicio()
                        return
                    }
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.trilha_sair_titulo)
                        .setMessage(R.string.trilha_sair_mensagem)
                        .setPositiveButton(R.string.trilha_sair_confirmar) { _, _ ->
                            irParaInicio()
                        }
                        .setNegativeButton(R.string.trilha_ficar, null)
                        .show()
                }
            }
        )
    }

    private fun configurarAcoesFixas() {
        binding.buttonIrQuestoes.setOnClickListener { rolarParaQuestao(0) }
        binding.buttonProximoTema.setOnClickListener { abrirProximoTema() }
        binding.buttonCertificado.setOnClickListener { emitirCertificado() }
        binding.buttonVideo.setOnClickListener { abrirVideo() }
        binding.buttonRefazer.setOnClickListener { confirmarRefazer() }
        binding.buttonInicio.setOnClickListener { irParaInicio() }
        binding.buttonErroInicio.setOnClickListener { irParaInicio() }
    }

    // ---------------------------------------------------------------------
    // Utilitarios de UI
    // ---------------------------------------------------------------------

    private fun carregarImagem(nome: String) {
        val imageId = resources.getIdentifier(nome, "drawable", requireContext().packageName)
        Glide.with(this)
            .load(imageId)
            .placeholder(R.drawable.side_nav_bar)
            .error(R.drawable.side_nav_bar)
            .into(binding.imageBanner)
    }

    private fun progressoDaQuestao(
        tema: TemaProgresso,
        chave: String,
        slot: Int
    ): QuestaoProgresso {
        val cfg = config ?: return QuestaoProgresso()
        val indice = cfg.indicesDoTema(chave).getOrNull(slot) ?: return QuestaoProgresso()
        return tema.questoes.find { it.indice == indice } ?: QuestaoProgresso(indice = indice)
    }

    private fun cardDoSlot(slot: Int): CardQuestaoTrilhaBinding = when (slot) {
        0 -> binding.cardQuestao1
        1 -> binding.cardQuestao2
        2 -> binding.cardQuestao3
        else -> error("Questão inválida: $slot")
    }

    private fun opcaoSelecionada(group: RadioGroup): Int? {
        val id = group.checkedRadioButtonId
        if (id == View.NO_ID) return null
        val view = group.findViewById<View>(id) ?: return null
        val index = group.indexOfChild(view)
        return index.takeIf { it >= 0 }
    }

    private fun rolarParaQuestao(slot: Int) {
        val alvo = cardDoSlot(slot).root
        binding.scrollTrilha.post {
            binding.scrollTrilha.smoothScrollTo(0, (alvo.top - dp(8)).coerceAtLeast(0))
        }
    }

    private fun rolarParaConclusao() {
        binding.scrollTrilha.post {
            binding.scrollTrilha.smoothScrollTo(
                0,
                (binding.cardConclusao.top - dp(8)).coerceAtLeast(0)
            )
        }
    }

    private fun ehUltimoTema(): Boolean {
        val cfg = config ?: return false
        val estadoAtual = estado ?: return false
        return estadoAtual.temaAtual == cfg.ordem.lastIndex
    }

    private fun agendarAutoAvanco() {
        if (bloquearAutoAvanco) return
        autoAdvancePendente = true
        handler.postDelayed({
            if (_binding == null) return@postDelayed
            if (!viewLifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                return@postDelayed
            }
            autoAdvancePendente = false
            abrirProximoTema()
        }, 1500L)
    }

    private fun juntarFeedback(base: String, questao: QuestaoConfig): String {
        val extra = questao.feedback?.trim().orEmpty()
        return if (extra.isEmpty()) base else "$base\n$extra"
    }

    private fun formatarPercentual(valor: Double): String =
        String.format(Locale("pt", "BR"), "%.1f", valor)

    private fun gerarCodigoCertificado(): String {
        val data = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val caracteres = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val sufixo = (1..6).map { caracteres.random() }.joinToString("")
        return "MVX-$data-$sufixo"
    }

    private fun dp(valor: Int): Int = (valor * resources.displayMetrics.density).toInt()
}
