package com.example.defsadigital.ui.relatos

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.defsadigital.ContentRepository
import com.example.defsadigital.Cursos
import com.example.defsadigital.R
import com.example.defsadigital.databinding.FragmentRelatosBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.json.JSONObject
import java.util.UUID

class RelatosFragment : Fragment(R.layout.fragment_relatos) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentRelatosBinding.bind(view)
        val context = requireContext()
        ContentRepository.carregarDados(context)
        val courses = Cursos.destinos.values.mapNotNull(ContentRepository::getConteudoPorChave)
        binding.relatoCurso.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item, courses.map { it.titulo }
        )
        val courseIndex = courses.indexOfFirst { it.chave == arguments?.getString(ARG_CURSO) }
        if (courseIndex >= 0) binding.relatoCurso.setSelection(courseIndex)

        val tickets = context.getSharedPreferences("relatos", Context.MODE_PRIVATE)
        showTickets(binding, tickets.all.values.filterIsInstance<String>())
        binding.relatoRegistrar.isEnabled = courses.isNotEmpty()
        binding.relatoRegistrar.setOnClickListener {
            val description = binding.relatoTexto.text.toString().trim()
            if (description.isEmpty()) {
                binding.relatoCampo.error = getString(R.string.relato_obrigatorio)
                return@setOnClickListener
            }

            val course = courses[binding.relatoCurso.selectedItemPosition]
            val protocol = "MVX-${UUID.randomUUID().toString().take(8).uppercase()}"
            val ticket = JSONObject()
                .put("protocolo", protocol)
                .put("tema", course.titulo)
                .put("descricao", description)
                .put("data", System.currentTimeMillis())
            if (!tickets.edit().putString(protocol, ticket.toString()).commit()) {
                binding.relatoCampo.error = getString(R.string.relato_falha)
                return@setOnClickListener
            }

            binding.relatoCampo.error = null
            binding.relatoTexto.text?.clear()
            showTickets(binding, tickets.all.values.filterIsInstance<String>())
            MaterialAlertDialogBuilder(context)
                .setTitle(getString(R.string.relato_ticket, protocol))
                .setMessage(R.string.relato_local)
                .setPositiveButton(android.R.string.ok, null)
                .show()
        }
    }

    private fun showTickets(binding: FragmentRelatosBinding, records: List<String>) {
        val history = binding.relatoHistorico
        history.removeAllViews()
        if (records.isEmpty()) return

        val context = requireContext()
        history.addView(TextView(context).apply {
            setText(R.string.relato_historico)
            setTextAppearance(android.R.style.TextAppearance_Medium)
        })
        records.map { JSONObject(it) }.sortedByDescending { it.getLong("data") }.forEach { ticket ->
            val title = getString(R.string.relato_ticket, ticket.getString("protocolo"))
            history.addView(com.google.android.material.button.MaterialButton(
                context, null, com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                text = "$title\n${ticket.getString("tema")}"
                isAllCaps = false
                setOnClickListener {
                    MaterialAlertDialogBuilder(context)
                        .setTitle(title)
                        .setMessage(ticket.getString("descricao"))
                        .setPositiveButton(android.R.string.ok, null)
                        .show()
                }
            })
        }
    }

    companion object {
        const val ARG_CURSO = "curso"
    }
}
