package com.example.defsadigital.ui.certificado

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.defsadigital.ContentRepository
import com.example.defsadigital.R
import com.example.defsadigital.Sessao
import com.example.defsadigital.databinding.FragmentCertificadoBinding
import com.example.defsadigital.db.CertificadosRepository
import com.example.defsadigital.trilha.Certificado
import com.example.defsadigital.trilha.Cpf
import com.example.defsadigital.trilha.ProgressoTrilha
import com.example.defsadigital.trilha.ProgressoTrilhaRepository
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.Locale

class CertificadoFragment : Fragment() {

    private var _binding: FragmentCertificadoBinding? = null
    private val binding get() = _binding!!

    private var estado: ProgressoTrilha? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCertificadoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        ContentRepository.carregarDados(requireContext())

        val config = ContentRepository.getTrilhaConfig()
        if (config == null) {
            mostrarIndisponivel()
            return
        }

        val repositorio = ProgressoTrilhaRepository(requireContext())
        val carregado = repositorio.carregar(config, ProgressoTrilhaRepository.EMAIL_PADRAO)
        estado = carregado
        val certificado = carregado.certificado

        if (certificado == null) {
            mostrarIndisponivel()
            return
        }

        mostrarCertificado(certificado, carregado)
        val temas = temasDoCertificado(certificado, config.ordem)
        binding.textCarga.text = getString(
            R.string.certificado_carga,
            temas.size,
            certificado.totalQuestoes
        )
        binding.textTemas.text = temas.joinToString("\n") { "• $it" }
        binding.buttonCompartilhar.setOnClickListener { compartilhar(certificado) }
        binding.buttonVoltar.setOnClickListener { voltarAoInicio() }
    }

    private fun mostrarCertificado(certificado: Certificado, estado: ProgressoTrilha) {
        binding.cardCertificado.isVisible = true
        binding.cardVerso.isVisible = true
        binding.cardIndisponivel.isVisible = false
        binding.buttonCompartilhar.isVisible = true

        val nome = certificado.nome.ifBlank {
            estado.colaborador?.nome?.takeIf { it.isNotBlank() }
                ?: getString(R.string.certificado_nome_fallback)
        }
        val email = estado.colaborador?.email ?: ProgressoTrilhaRepository.EMAIL_PADRAO

        binding.textNome.text = nome
        binding.textEmail.isVisible = Sessao.administrador(requireContext())
        binding.textEmail.text = getString(R.string.certificado_email, email)
        val cpf = certificado.cpf.ifBlank { estado.colaborador?.cpf.orEmpty() }
        if (Cpf.valido(cpf)) {
            binding.textCpf.isVisible = true
            binding.textCpf.text = getString(R.string.certificado_cpf, Cpf.formatar(cpf))
        } else {
            binding.textCpf.isVisible = false
        }
        binding.textAproveitamento.text = getString(
            R.string.certificado_aproveitamento,
            certificado.acertos,
            certificado.totalQuestoes,
            formatarPercentual(certificado.percentual)
        )
        binding.textEmissao.text = getString(
            R.string.certificado_emissao,
            formatarData(certificado.emitidoEm)
        )
        binding.textCodigo.text = getString(R.string.certificado_codigo, certificado.codigo)
    }

    private fun mostrarIndisponivel() {
        binding.cardCertificado.isVisible = false
        binding.cardVerso.isVisible = false
        binding.cardIndisponivel.isVisible = true
        binding.buttonCompartilhar.isVisible = false
        binding.buttonVoltar.setOnClickListener { voltarAoInicio() }
    }

    private fun compartilhar(certificado: Certificado) {
        val estadoAtual = estado
        val email = estadoAtual?.colaborador?.email ?: ProgressoTrilhaRepository.EMAIL_PADRAO
        try {
            val ordem = ContentRepository.getTrilhaConfig()?.ordem.orEmpty()
            val emailExibido = if (Sessao.administrador(requireContext())) email else ""
            val uri = CertificadoPdf.gerar(
                requireContext(), certificado, emailExibido, temasDoCertificado(certificado, ordem)
            )
            CertificadoPdf.compartilhar(requireContext(), uri)
        } catch (e: Exception) {
            Snackbar.make(
                binding.root,
                R.string.certificado_erro_pdf,
                Snackbar.LENGTH_LONG
            ).show()
        }
    }

    private fun temasDoCertificado(certificado: Certificado, ordem: List<String>): List<String> {
        return certificado.temas
            ?: CertificadosRepository(requireContext()).buscarTemas(certificado.codigo)
            ?: ordem.filter { it != "marco_civil" }
                .map { ContentRepository.getConteudoPorChave(it)?.titulo ?: it }
    }

    private fun voltarAoInicio() {
        val nav = findNavController()
        if (!nav.popBackStack(R.id.nav_inicio, false)) {
            nav.navigate(R.id.nav_inicio)
        }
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
