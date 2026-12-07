package com.example.defsadigital

import android.content.DialogInterface
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.InputType
import android.view.Menu
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.drawerlayout.widget.DrawerLayout
import androidx.navigation.findNavController
import androidx.navigation.navOptions
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import com.example.defsadigital.databinding.ActivityMainBinding
import com.example.defsadigital.db.UsuariosRepository
import com.example.defsadigital.ui.relatos.RelatosFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.navigation.NavigationView
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityMainBinding
    private var drawerIconTint: ColorStateList? = null
    private val progressoListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key in Cursos.destinos.values) atualizarIcones()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Sessao.ativa(this)) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // A linha ContentRepository.carregarDados(this) foi REMOVIDA daqui.

        setSupportActionBar(binding.appBarMain.toolbar)

        val drawerLayout: DrawerLayout = binding.drawerLayout
        val navView: NavigationView = binding.navView
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        val admin = Sessao.administrador(this)
        navView.getHeaderView(0).findViewById<TextView>(R.id.textView).text =
            if (admin) Credenciais.EMAIL else Sessao.nome(this)
        navView.menu.findItem(R.id.nav_relatos).isVisible = admin

        appBarConfiguration = AppBarConfiguration(
            Cursos.destinos.keys + setOf(R.id.nav_inicio, R.id.nav_relatos),
            drawerLayout
        )

        setupActionBarWithNavController(navController, appBarConfiguration)

        navView.setNavigationItemSelectedListener { item ->
            if (item.itemId == R.id.menu_sair) {
                drawerLayout.closeDrawer(navView)
                Sessao.sair(this)
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
                return@setNavigationItemSelectedListener true
            }
            if (!admin && item.itemId != R.id.nav_inicio && item.itemId != R.id.menu_alterar_senha) {
                drawerLayout.closeDrawer(navView)
                return@setNavigationItemSelectedListener true
            }
            if (item.itemId == R.id.menu_alterar_senha) {
                drawerLayout.closeDrawer(navView)
                pedirNovaSenha()
                return@setNavigationItemSelectedListener true
            }
            if (item.itemId != navController.currentDestination?.id) {
                // Cada item do menu abre o destino escolhido, sem restaurar telas acima dele.
                navController.navigate(item.itemId, null, navOptions {
                    launchSingleTop = true
                    popUpTo(R.id.nav_inicio)
                })
            }
            drawerLayout.closeDrawer(navView)
            true
        }
        drawerIconTint = navView.itemIconTintList
        navView.itemIconTintList = null
        atualizarIcones()
        Cursos.progresso(this).registerOnSharedPreferenceChangeListener(progressoListener)

        val fab = binding.appBarMain.fab
        navController.addOnDestinationChangedListener { _, destination, _ ->
            navView.setCheckedItem(destination.id)
            fab.isVisible = admin && destination.id != R.id.nav_relatos &&
                destination.id != R.id.nav_trilha &&
                destination.id != R.id.nav_certificado
        }
        fab.setOnClickListener {
            val courseKey = Cursos.destinos[navController.currentDestination?.id]
            navController.navigate(
                R.id.nav_relatos,
                bundleOf(RelatosFragment.ARG_CURSO to courseKey)
            )
        }
    }

    private fun atualizarIcones() {
        val menu = binding.navView.menu
        for (index in 0 until menu.size()) {
            val item = menu.getItem(index)
            val icon = item.icon ?: continue
            val courseKey = Cursos.destinos[item.itemId]
            val tint = if (courseKey != null && Cursos.concluido(this, courseKey)) {
                getColorStateList(R.color.curso_concluido_verde)
            } else {
                drawerIconTint
            }
            item.icon = DrawableCompat.wrap(icon).mutate().also {
                DrawableCompat.setTintList(it, tint)
            }
        }
    }

    /**
     * "Alterar senha" do menu lateral: valida a senha atual e grava a nova
     * no aparelho (Credenciais). O e-mail de acesso permanece fixo.
     */
    private fun pedirNovaSenha() {
        val inputAtual = EditText(this).apply {
            hint = getString(R.string.senha_atual_dica)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val inputNova = EditText(this).apply {
            hint = getString(R.string.senha_nova_dica)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val inputConfirma = EditText(this).apply {
            hint = getString(R.string.senha_confirma_dica)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val lateral = dp(20)
            setPadding(lateral, dp(8), lateral, 0)
            fun params() = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            addView(inputAtual, params())
            addView(inputNova, params())
            addView(inputConfirma, params())
        }
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.senha_dialog_titulo)
            .setView(container)
            .setPositiveButton(R.string.senha_salvar, null)
            .setNegativeButton(R.string.trilha_cancelar, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val atual = inputAtual.text.toString()
                val nova = inputNova.text.toString()
                val confirma = inputConfirma.text.toString()
                when {
                    !senhaAtualCorreta(atual) ->
                        inputAtual.error = getString(R.string.senha_atual_errada)
                    nova.length < 4 ->
                        inputNova.error = getString(R.string.senha_curta)
                    nova != confirma ->
                        inputConfirma.error = getString(R.string.senha_nao_conferem)
                    else -> {
                        if (Sessao.administrador(this)) {
                            Credenciais.alterar(this, nova)
                        } else {
                            UsuariosRepository(this).atualizarSenha(Sessao.usuarioId(this), nova)
                        }
                        dialog.dismiss()
                        Snackbar.make(
                            binding.root,
                            R.string.senha_alterada,
                            Snackbar.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
        dialog.show()
    }

    private fun senhaAtualCorreta(senha: String): Boolean {
        if (Sessao.administrador(this)) return Credenciais.confere(this, senha)
        val usuario = UsuariosRepository(this).autenticar(Sessao.nome(this), senha)
        return usuario?.id == Sessao.usuarioId(this)
    }

    private fun dp(valor: Int): Int = (valor * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        Cursos.progresso(this).unregisterOnSharedPreferenceChangeListener(progressoListener)
        super.onDestroy()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main, menu)
        return true
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }
}
