package com.example.defsadigital.ui.quiz

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import com.example.defsadigital.ContentRepository
import com.example.defsadigital.Cursos
import com.example.defsadigital.R
import com.example.defsadigital.databinding.FragmentQuizBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlin.random.Random

class QuizFragment : DialogFragment() {

    private var questionIndex = 0
    private var score = 0
    private var attemptSeed = 0

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val context = requireContext()
        val courseKey = requireNotNull(requireArguments().getString(ARG_CURSO))
        ContentRepository.carregarDados(context)
        val questions = ContentRepository.getAvaliacao(courseKey)
        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(R.string.questionario_fixacao)

        if (questions.size != TOTAL_QUESTIONS) {
            return dialog.setMessage(R.string.questionario_indisponivel)
                .setPositiveButton(android.R.string.ok, null)
                .create()
        }

        questionIndex = savedInstanceState?.getInt("questionIndex") ?: 0
        score = savedInstanceState?.getInt("score") ?: 0
        attemptSeed = savedInstanceState?.getInt("attemptSeed") ?: Random.nextInt()
        val binding = FragmentQuizBinding.inflate(LayoutInflater.from(dialog.context))
        val options = listOf(binding.radioOption1, binding.radioOption2, binding.radioOption3)

        fun showQuestion() {
            val question = questions[questionIndex]
            val order = question.opcoes.indices.shuffled(Random(attemptSeed xor questionIndex))
            binding.radiogroupOptions.clearCheck()
            binding.textQuizStatus.text =
                getString(R.string.questionario_progresso, questionIndex, questions.size)
            binding.textQuestion.text = question.pergunta
            binding.textFeedback.setText(R.string.questionario_instrucao)
            options.zip(order).forEach { (button, index) -> button.text = question.opcoes[index] }
            binding.buttonSubmitQuiz.setText(
                if (questionIndex == questions.lastIndex) R.string.questionario_resultados
                else R.string.questionario_proxima
            )

            binding.buttonSubmitQuiz.setOnClickListener {
                val selectedId = binding.radiogroupOptions.checkedRadioButtonId
                val selected = options.indexOfFirst { it.id == selectedId }
                if (selected < 0) {
                    binding.textFeedback.setText(R.string.questionario_selecionar)
                    return@setOnClickListener
                }

                if (order[selected] == question.resposta_correta) score++
                if (questionIndex < questions.lastIndex) {
                    questionIndex++
                    showQuestion()
                } else {
                    val passed = score >= PASSING_SCORE
                    if (passed) Cursos.concluir(context, courseKey)
                    parentFragmentManager.setFragmentResult(
                        RESULTADO, bundleOf(ACERTOS to score, APROVADO to passed)
                    )
                    dismiss()
                }
            }
        }

        showQuestion()
        return dialog.setView(binding.root)
            .setNegativeButton(R.string.questionario_cancelar, null)
            .create()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("questionIndex", questionIndex)
        outState.putInt("score", score)
        outState.putInt("attemptSeed", attemptSeed)
    }

    companion object {
        const val TOTAL_QUESTIONS = 6
        const val RESULTADO = "resultado_avaliacao"
        const val ACERTOS = "acertos"
        const val APROVADO = "aprovado"
        private const val ARG_CURSO = "curso"
        private const val PASSING_SCORE = 4

        fun abrir(courseKey: String) = QuizFragment().apply {
            arguments = bundleOf(ARG_CURSO to courseKey)
        }
    }
}
