package com.example.defsadigital.ui.home

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import com.example.defsadigital.databinding.DialogCampanhaConteudoBinding
import com.example.defsadigital.databinding.DialogCampanhaTopoBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class CampanhaDialog : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val campanha = Campanha.valueOf(requireNotNull(requireArguments().getString(ARG_CAMPANHA)))
        val builder = MaterialAlertDialogBuilder(requireContext())
        val inflater = LayoutInflater.from(builder.context)
        val topo = DialogCampanhaTopoBinding.inflate(inflater)
        val conteudo = DialogCampanhaConteudoBinding.inflate(inflater)

        topo.fecharCampanha.setOnClickListener { dismiss() }
        conteudo.campanhaImagem.setImageResource(campanha.imagem)
        conteudo.campanhaTitulo.setText(campanha.titulo)
        conteudo.campanhaTexto.setText(campanha.texto)

        return builder.setCustomTitle(topo.root)
            .setView(conteudo.root)
            .create()
    }

    companion object {
        private const val ARG_CAMPANHA = "campanha"

        fun abrir(campanha: Campanha) = CampanhaDialog().apply {
            arguments = bundleOf(ARG_CAMPANHA to campanha.name)
        }
    }
}
