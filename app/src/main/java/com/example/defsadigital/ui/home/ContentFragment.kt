package com.example.defsadigital.ui.home

import android.os.Bundle
import android.content.DialogInterface
import android.text.InputType
import android.widget.EditText
import android.widget.Toast
import android.text.Html
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.example.defsadigital.ContentRepository
import com.example.defsadigital.Cursos
import com.example.defsadigital.Credenciais
import com.example.defsadigital.trilha.Colaborador
import com.example.defsadigital.R
import com.example.defsadigital.databinding.FragmentContentBinding
import com.example.defsadigital.trilha.ProgressoTrilha
import com.example.defsadigital.trilha.ProgressoTrilhaRepository
import com.example.defsadigital.trilha.TrilhaConfig
import com.example.defsadigital.trilha.TrilhaEngine
import com.example.defsadigital.ui.quiz.QuizFragment
import com.example.defsadigital.ui.relatos.RelatosFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

class ContentFragment : Fragment() {

    private var _binding: FragmentContentBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentContentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ContentRepository.carregarDados(requireContext())

        val destinationId = findNavController().currentDestination?.id
        val courseKey = Cursos.destinos[destinationId]
        val contentKey = courseKey ?: "inicio_corp"
        childFragmentManager.setFragmentResultListener(QuizFragment.RESULTADO, viewLifecycleOwner) { _, result ->
            renderActions()
            val message = if (result.getBoolean(QuizFragment.APROVADO)) {
                R.string.questionario_aprovado
            } else {
                R.string.questionario_reprovado
            }
            Snackbar.make(
                binding.root,
                getString(message, result.getInt(QuizFragment.ACERTOS), QuizFragment.TOTAL_QUESTIONS),
                Snackbar.LENGTH_LONG
            ).show()
        }
        // Busca o conteúdo correspondente no nosso repositório
        val conteudo = ContentRepository.getConteudoPorChave(contentKey)

        // Atualiza a tela com as informações encontradas
        conteudo?.let {
            binding.textTitle.text = it.titulo

            // Converte o texto com tags HTML para um texto formatado
            val textoFormatado = Html.fromHtml(it.texto, Html.FROM_HTML_MODE_LEGACY)
            binding.textBody.text = textoFormatado

            if (destinationId == R.id.nav_inicio) {
                showCampaigns()
                it.texto_apos_banners?.let { guide ->
                    binding.portalGuide.text = Html.fromHtml(guide, Html.FROM_HTML_MODE_LEGACY)
                    binding.portalGuide.isVisible = true
                }
            }

            // Lógica para carregar a imagem
            val imageName = it.chave_imagem
            val imageId = resources.getIdentifier(imageName, "drawable", requireContext().packageName)

            Glide.with(this)
                .load(imageId)
                .placeholder(R.drawable.side_nav_bar)
                .error(R.drawable.side_nav_bar)
                .into(binding.imageHeader)
        }
    }

    private fun showCampaigns() {
        val banners = binding.campaignBanners
        val tag = "campanha"
        banners.isVisible = true
        Campanha.entries.forEach { campanha ->
            val banner = layoutInflater.inflate(R.layout.item_campanha_banner, banners, false) as ImageView
            banner.setImageResource(campanha.imagem)
            banner.contentDescription = getString(R.string.campanha_abrir, getString(campanha.titulo))
            banner.setOnClickListener {
                if (childFragmentManager.findFragmentByTag(tag) == null) {
                    CampanhaDialog.abrir(campanha).showNow(childFragmentManager, tag)
                }
            }
            banners.addView(banner)
        }
    }

    override fun onResume() {
        super.onResume()
        renderActions()
    }

    private fun renderActions() {
        val destinationId = findNavController().currentDestination?.id
        val courseKey = Cursos.destinos[destinationId]
        binding.contentActions.removeAllViews()

        if (destinationId == R.id.nav_inicio) {
            renderHomeActions()
            return
        }

        if (courseKey == null) return

        if (Cursos.concluido(requireContext(), courseKey)) {
            addAction(getString(R.string.leitura_concluida)).isEnabled = false
        } else {
            val tag = "avaliacao_curso"
            addAction(getString(R.string.marcar_concluido)) {
                if (childFragmentManager.findFragmentByTag(tag) == null) {
                    QuizFragment.abrir(courseKey).showNow(childFragmentManager, tag)
                }
            }
        }

        addAction(getString(R.string.relatos)) {
            findNavController().navigate(
                R.id.nav_relatos,
                bundleOf(RelatosFragment.ARG_CURSO to courseKey)
            )
        }
    }

    /**
     * Home da trilha: um unico caminho sequencial. A lista de temas sai daqui
     * para impedir que o colaborador pule etapas. Relatos continua como extra;
     * o gibi e o tema final da trilha.
     */
    private fun renderHomeActions() {
        val config = ContentRepository.getTrilhaConfig()
        val heading = TextView(requireContext()).apply {
            text = getString(R.string.trilha_titulo)
            setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Subtitle1)
            setPadding(0, dp(8), 0, dp(4))
        }
        binding.contentActions.addView(heading)

        if (config == null) {
            addAction(getString(R.string.trilha_indisponivel)).isEnabled = false
        } else {
            val repositorio = ProgressoTrilhaRepository(requireContext())
            val estado = repositorio.carregar(config, ProgressoTrilhaRepository.EMAIL_PADRAO)
            val configAtual = config.paraTemas(estado.temasSelecionados)
            val concluidos = TrilhaEngine.temasConcluidos(estado, configAtual)
            val iniciou = estado.temas.values.any { tema ->
                tema.concluido || tema.questoes.any { it.tentativas > 0 }
            }
            val concluida = TrilhaEngine.trilhaConcluida(estado, configAtual)

            binding.contentActions.addView(TextView(requireContext()).apply {
                text = getString(R.string.trilha_progresso, concluidos, configAtual.ordem.size)
                setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Body2)
                setPadding(0, 0, 0, dp(10))
            })

            val rotulo = when {
                concluida -> getString(R.string.trilha_ver_resultado)
                iniciou -> getString(R.string.trilha_continuar)
                else -> getString(R.string.trilha_iniciar)
            }
            addAction(rotulo, outlined = false) {
                if (!iniciou && estado.temasSelecionados == null) {
                    autenticarResponsavel(repositorio, estado, config)
                } else {
                    findNavController().navigate(R.id.nav_trilha)
                }
            }

            if (estado.certificado != null) {
                addAction(getString(R.string.trilha_certificado_disponivel)) {
                    findNavController().navigate(R.id.nav_certificado)
                }
            }

            if (iniciou) {
                addAction(getString(R.string.trilha_reiniciar)) {
                    confirmarReset(repositorio, estado, config)
                }
            }
        }

        addAction(getString(R.string.relatos)) {
            findNavController().navigate(R.id.nav_relatos)
        }
    }

    private fun autenticarResponsavel(
        repositorio: ProgressoTrilhaRepository,
        estado: ProgressoTrilha,
        config: TrilhaConfig
    ) {
        val senha = EditText(requireContext()).apply {
            hint = "Senha do responsável"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        val dialogo = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Preparar avaliação")
            .setMessage("O responsável deve confirmar a senha para escolher as matérias.")
            .setView(senha)
            .setPositiveButton("Continuar", null)
            .setNegativeButton(R.string.trilha_cancelar, null)
            .create()
        dialogo.setOnShowListener {
            dialogo.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                if (!Credenciais.confere(requireContext(), senha.text.toString())) {
                    senha.error = "Senha incorreta."
                } else {
                    dialogo.dismiss()
                    escolherMaterias(repositorio, estado, config)
                }
            }
        }
        dialogo.show()
    }

    private fun escolherMaterias(
        repositorio: ProgressoTrilhaRepository,
        estado: ProgressoTrilha,
        config: TrilhaConfig
    ) {
        val selecionados = BooleanArray(config.ordem.size) { true }
        val nomes = config.ordem.map { chave ->
            ContentRepository.getConteudoPorChave(chave)?.titulo ?: chave
        }.toTypedArray()
        val dialogo = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Matérias da avaliação")
            .setMultiChoiceItems(nomes, selecionados) { _, indice, marcado ->
                selecionados[indice] = marcado
            }
            .setPositiveButton("Iniciar", null)
            .setNegativeButton(R.string.trilha_cancelar, null)
            .create()
        dialogo.setOnShowListener {
            dialogo.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val temas = config.ordem.filterIndexed { indice, _ -> selecionados[indice] }
                if (temas.isEmpty()) {
                    Toast.makeText(requireContext(), "Selecione pelo menos uma matéria.", Toast.LENGTH_LONG).show()
                } else {
                    val nova = estado.copy(
                        colaborador = Colaborador(email = ProgressoTrilhaRepository.EMAIL_PADRAO),
                        temaAtual = 0,
                        temas = emptyMap(),
                        temasSelecionados = temas,
                        certificadoDaTentativa = false
                    )
                    repositorio.salvarSincrono(TrilhaEngine.normalizar(nova, config.paraTemas(temas)))
                    dialogo.dismiss()
                    findNavController().navigate(R.id.nav_trilha)
                }
            }
        }
        dialogo.show()
    }

    private fun confirmarReset(
        repositorio: ProgressoTrilhaRepository,
        estado: ProgressoTrilha,
        config: TrilhaConfig
    ) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.trilha_reiniciar_titulo)
            .setMessage(R.string.trilha_reiniciar_mensagem)
            .setPositiveButton(R.string.trilha_reiniciar) { _, _ ->
                repositorio.resetar(estado, config)
                renderActions()
                Snackbar.make(
                    binding.root,
                    R.string.trilha_reiniciar,
                    Snackbar.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton(R.string.trilha_cancelar, null)
            .show()
    }

    private fun addAction(
        title: String,
        outlined: Boolean = true,
        action: (() -> Unit)? = null
    ): MaterialButton {
        val estilo = if (outlined) {
            com.google.android.material.R.attr.materialButtonOutlinedStyle
        } else {
            com.google.android.material.R.attr.materialButtonStyle
        }
        return MaterialButton(requireContext(), null, estilo).apply {
            text = title
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
            if (action != null) setOnClickListener { action() }
            binding.contentActions.addView(this)
        }
    }

    private fun dp(valor: Int): Int = (valor * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
