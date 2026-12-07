package com.example.defsadigital.ui.home

import android.os.Bundle
import android.text.Html
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.example.defsadigital.ContentRepository
import com.example.defsadigital.Cursos
import com.example.defsadigital.R
import com.example.defsadigital.databinding.FragmentContentBinding
import com.example.defsadigital.ui.quiz.QuizFragment
import com.example.defsadigital.ui.relatos.RelatosFragment
import com.google.android.material.button.MaterialButton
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
        val courseKey = Cursos.destinos[findNavController().currentDestination?.id]
        binding.contentActions.removeAllViews()
        if (courseKey == null) {
            addAction(getString(R.string.gibi_abrir)) {
                findNavController().navigate(R.id.nav_gibi)
            }
            val total = Cursos.destinos.size
            val completed = Cursos.destinos.values.count { Cursos.concluido(requireContext(), it) }
            val heading = TextView(requireContext()).apply {
                text = getString(R.string.catalogo_cursos) + "\n" +
                    getString(R.string.progresso_cursos, completed, total)
                setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Subtitle1)
            }
            binding.contentActions.addView(heading)
            Cursos.destinos.forEach { (destination, key) ->
                val course = ContentRepository.getConteudoPorChave(key) ?: return@forEach
                val title = if (Cursos.concluido(requireContext(), key)) {
                    getString(R.string.curso_concluido, course.titulo)
                } else {
                    course.titulo
                }
                addAction(title) { findNavController().navigate(destination) }
            }
            return
        }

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

    private fun addAction(title: String, action: (() -> Unit)? = null): MaterialButton {
        return MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = title
            isAllCaps = false
            if (action != null) setOnClickListener { action() }
            binding.contentActions.addView(this)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
