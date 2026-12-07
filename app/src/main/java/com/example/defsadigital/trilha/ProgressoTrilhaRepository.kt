package com.example.defsadigital.trilha

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.example.defsadigital.Sessao
import com.example.defsadigital.db.UsuariosRepository

/**
 * Persistencia simples em SharedPreferences: `trilha_progresso` / `estado_v1`.
 *
 * O volume e pequeno (17 temas, de 1 a 2 questoes cada), por isso nao usamos Room.
 * O e-mail do colaborador funciona como identidade: se mudar, o estado recomeca.
 */
class ProgressoTrilhaRepository(context: Context) {

    private val appContext = context.applicationContext
    private val usuarioId = Sessao.usuarioId(appContext)
    private val prefs = appContext.getSharedPreferences(
        if (usuarioId > 0) "${PREFS}_usuario_$usuarioId" else PREFS,
        Context.MODE_PRIVATE
    )
    private val gson = Gson()

    /**
     * Le o estado salvo e o normaliza contra a configuracao atual.
     * Se nao existir estado ou o e-mail for outro, cria um estado limpo.
     */
    fun carregar(config: TrilhaConfig, email: String): ProgressoTrilha {
        val json = prefs.getString(CHAVE_ESTADO, null)
        val salvo = try {
            if (json.isNullOrBlank()) null else gson.fromJson(json, ProgressoTrilha::class.java)
        } catch (e: Exception) {
            Log.e(TAG, "Estado da trilha corrompido; comecando do zero.", e)
            null
        }

        val usuario = if (usuarioId > 0) {
            requireNotNull(UsuariosRepository(appContext).buscar(usuarioId)) {
                "Usuário da sessão não encontrado."
            }
        } else null
        var estado = if (salvo == null || salvo.colaborador?.email != email) {
            ProgressoTrilha(
                versao = ProgressoTrilha.VERSAO_ATUAL,
                colaborador = Colaborador(nome = usuario?.nome.orEmpty(), email = email),
                temasSelecionados = usuario?.temas
            )
        } else {
            salvo
        }
        if (usuario == null && salvo != null && estado.temasSelecionados == null &&
            estado.temas.isNotEmpty() && "marco_civil" !in estado.temas
        ) {
            val anteriores = config.ordem.filter { it in estado.temas }
            if (anteriores.isNotEmpty()) {
                estado = estado.copy(temasSelecionados = anteriores)
                salvarSincrono(estado)
            }
        }
        if (usuario != null && estado.temasSelecionados != usuario.temas) {
            estado = ProgressoTrilha(
                colaborador = estado.colaborador,
                certificado = estado.certificado,
                temasSelecionados = usuario.temas,
                certificadoDaTentativa = false
            )
            salvarSincrono(estado)
        }
        return TrilhaEngine.normalizar(estado, config.paraTemas(estado.temasSelecionados))
    }

    /** Gravacao normal (assincrona). */
    fun salvar(estado: ProgressoTrilha) {
        prefs.edit().putString(CHAVE_ESTADO, gson.toJson(estado)).apply()
    }

    /** Gravacao sincrona para pontos criticos (certificado, saida da trilha). */
    fun salvarSincrono(estado: ProgressoTrilha) {
        prefs.edit().putString(CHAVE_ESTADO, gson.toJson(estado)).commit()
    }

    fun resetar(estadoAtual: ProgressoTrilha, config: TrilhaConfig): ProgressoTrilha {
        val reiniciado = TrilhaEngine.reiniciar(estadoAtual, config)
        val novo = if (usuarioId > 0) {
            TrilhaEngine.normalizar(
                reiniciado.copy(temasSelecionados = estadoAtual.temasSelecionados),
                config
            )
        } else reiniciado
        salvarSincrono(novo)
        return novo
    }

    fun atualizarColaborador(
        estado: ProgressoTrilha,
        nome: String,
        cpf: String
    ): ProgressoTrilha {
        val novo = estado.copy(
            colaborador = (estado.colaborador ?: Colaborador(email = EMAIL_PADRAO)).copy(
                nome = nome.trim(),
                cpf = Cpf.apenasDigitos(cpf)
            )
        )
        salvar(novo)
        return novo
    }

    companion object {
        private const val TAG = "ProgressoTrilha"
        private const val PREFS = "trilha_progresso"
        private const val CHAVE_ESTADO = "estado_v1"

        /**
         * Login atual aceita apenas este e-mail (credenciais fixas do MVP).
         * Mantido em um so lugar para facilitar a troca por autenticacao real.
         */
        const val EMAIL_PADRAO = "seguranca@mvx.com"
    }
}
