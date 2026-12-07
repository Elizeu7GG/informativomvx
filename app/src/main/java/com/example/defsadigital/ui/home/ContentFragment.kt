package com.example.defsadigital.ui.home

import android.os.Bundle
import android.content.DialogInterface
import android.text.InputType
import android.widget.EditText
import android.widget.Toast
import android.database.sqlite.SQLiteConstraintException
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
import com.example.defsadigital.Sessao
import com.example.defsadigital.db.UsuariosRepository
import com.example.defsadigital.db.Usuario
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
                    binding.portalGuide.text = if (Sessao.administrador(requireContext())) {
                        Html.fromHtml(guide, Html.FROM_HTML_MODE_LEGACY)
                    } else {
                        "Sua avaliação foi preparada pelo administrador. Abra Minha prova para começar."
                    }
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

        if (courseKey == null || !Sessao.administrador(requireContext())) return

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
        val admin = Sessao.administrador(requireContext())
        if (admin && config != null) {
            addAction("Cadastrar usuário e prova", outlined = false) {
                cadastrarUsuario(config)
            }
            addAction("Ver usuários cadastrados") {
                listarUsuarios()
            }
            addAction("Visualizar todas as questões") {
                visualizarQuestoes(config)
            }
        }
        val heading = TextView(requireContext()).apply {
            text = if (admin) "Demonstração da trilha completa" else "Minha prova"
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
                findNavController().navigate(R.id.nav_trilha)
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

        if (admin) {
            addAction(getString(R.string.relatos)) {
                findNavController().navigate(R.id.nav_relatos)
            }
        }
    }

    private fun cadastrarUsuario(config: TrilhaConfig) {
        val nome = EditText(requireContext()).apply {
            hint = "Nome completo de acesso"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        }
        val senha = EditText(requireContext()).apply {
            hint = "Senha inicial (mínimo 4 caracteres)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(nome)
            addView(senha)
        }
        val dialogo = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Cadastrar usuário")
            .setView(container)
            .setPositiveButton("Escolher matérias", null)
            .setNegativeButton(R.string.trilha_cancelar, null)
            .create()
        dialogo.setOnShowListener {
            dialogo.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val nomeDigitado = nome.text.toString().trim()
                val senhaDigitada = senha.text.toString()
                when {
                    nomeDigitado.isBlank() || nomeDigitado.equals(Credenciais.EMAIL, true) ->
                        nome.error = "Informe um nome de usuário válido."
                    senhaDigitada.length < 4 ->
                        senha.error = "Use pelo menos 4 caracteres."
                    else -> {
                        dialogo.dismiss()
                        selecionarProva(config, nomeDigitado, senhaDigitada)
                    }
                }
            }
        }
        dialogo.show()
    }

    private fun selecionarProva(config: TrilhaConfig, nome: String, senha: String) {
        val selecionados = BooleanArray(config.ordem.size)
        val nomes = config.ordem.map { chave ->
            ContentRepository.getConteudoPorChave(chave)?.titulo ?: chave
        }.toTypedArray()
        val dialogo = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Matérias para $nome")
            .setMultiChoiceItems(nomes, selecionados) { _, indice, marcado ->
                selecionados[indice] = marcado
            }
            .setPositiveButton("Cadastrar", null)
            .setNegativeButton(R.string.trilha_cancelar, null)
            .create()
        dialogo.setOnShowListener {
            dialogo.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val temas = config.ordem.filterIndexed { indice, _ -> selecionados[indice] }
                if (temas.isEmpty()) {
                    Toast.makeText(requireContext(), "Selecione pelo menos uma matéria.", Toast.LENGTH_LONG).show()
                } else {
                    try {
                        UsuariosRepository(requireContext()).cadastrar(nome, senha, temas)
                        dialogo.dismiss()
                        Snackbar.make(binding.root, "Usuário e prova cadastrados.", Snackbar.LENGTH_LONG).show()
                    } catch (e: SQLiteConstraintException) {
                        Toast.makeText(requireContext(), "Já existe um usuário com esse nome.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        dialogo.show()
    }

    private fun listarUsuarios() {
        val usuarios = UsuariosRepository(requireContext()).listar()
        if (usuarios.isEmpty()) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Usuários e provas")
                .setMessage("Nenhum usuário cadastrado.")
                .setPositiveButton("Fechar", null)
                .show()
            return
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Usuários cadastrados")
            .setItems(usuarios.map { it.nome }.toTypedArray()) { _, indice ->
                detalhesUsuario(usuarios[indice])
            }
            .setNegativeButton("Fechar", null)
            .show()
    }

    private fun detalhesUsuario(usuario: Usuario) {
        val materias = usuario.temas.map { chave ->
            ContentRepository.getConteudoPorChave(chave)?.titulo ?: chave
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(usuario.nome)
            .setMessage("Matérias da prova:\n" + materias.joinToString("\n") { "• $it" })
            .setPositiveButton("Alterar prova") { _, _ -> alterarProva(usuario) }
            .setNeutralButton("Trocar senha") { _, _ -> redefinirSenha(usuario) }
            .setNegativeButton("Fechar", null)
            .show()
    }

    private fun alterarProva(usuario: Usuario) {
        val config = ContentRepository.getTrilhaConfig() ?: return
        val selecionados = BooleanArray(config.ordem.size) { config.ordem[it] in usuario.temas }
        val nomes = config.ordem.map { chave ->
            ContentRepository.getConteudoPorChave(chave)?.titulo ?: chave
        }.toTypedArray()
        val dialogo = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Prova de ${usuario.nome}")
            .setMultiChoiceItems(nomes, selecionados) { _, indice, marcado -> selecionados[indice] = marcado }
            .setPositiveButton("Continuar", null)
            .setNegativeButton(R.string.trilha_cancelar, null)
            .create()
        dialogo.setOnShowListener {
            dialogo.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val temas = config.ordem.filterIndexed { indice, _ -> selecionados[indice] }
                if (temas.isEmpty()) {
                    Toast.makeText(requireContext(), "Selecione pelo menos uma matéria.", Toast.LENGTH_LONG).show()
                } else if (temas == usuario.temas) {
                    dialogo.dismiss()
                } else {
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Alterar prova")
                        .setMessage("A alteração reinicia as respostas dessa pessoa. O certificado já emitido será preservado.")
                        .setPositiveButton("Alterar") { _, _ ->
                            UsuariosRepository(requireContext()).atualizarTemas(usuario.id, temas)
                            dialogo.dismiss()
                            Snackbar.make(binding.root, "Prova atualizada.", Snackbar.LENGTH_LONG).show()
                        }
                        .setNegativeButton(R.string.trilha_cancelar, null)
                        .show()
                }
            }
        }
        dialogo.show()
    }

    private fun redefinirSenha(usuario: Usuario) {
        val senha = EditText(requireContext()).apply {
            hint = "Nova senha"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val dialogo = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Senha de ${usuario.nome}")
            .setView(senha)
            .setPositiveButton("Salvar", null)
            .setNegativeButton(R.string.trilha_cancelar, null)
            .create()
        dialogo.setOnShowListener {
            dialogo.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val nova = senha.text.toString()
                if (nova.length < 4) {
                    senha.error = "Use pelo menos 4 caracteres."
                } else {
                    UsuariosRepository(requireContext()).atualizarSenha(usuario.id, nova)
                    dialogo.dismiss()
                    Snackbar.make(binding.root, "Senha atualizada.", Snackbar.LENGTH_LONG).show()
                }
            }
        }
        dialogo.show()
    }

    private fun visualizarQuestoes(config: TrilhaConfig) {
        val conteudo = config.ordem.map { chave ->
            val titulo = ContentRepository.getConteudoPorChave(chave)?.titulo ?: chave
            val questoes = ContentRepository.getQuestoesConfiguradas(chave)
            val texto = questoes.mapIndexed { indice, questao ->
                "${indice + 1}. ${questao.pergunta}\n" +
                    questao.opcoes.mapIndexed { opcao, textoOpcao ->
                        "${('A'.code + opcao).toChar()}) $textoOpcao"
                    }.joinToString("\n")
            }.joinToString("\n\n")
            "$titulo\n\n$texto"
        }.joinToString("\n\n────────────────\n\n")
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Demonstração das questões")
            .setMessage(conteudo)
            .setPositiveButton("Fechar", null)
            .show()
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
