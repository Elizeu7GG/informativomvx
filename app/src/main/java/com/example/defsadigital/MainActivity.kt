package com.example.defsadigital

import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Menu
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
import com.example.defsadigital.ui.relatos.RelatosFragment
import com.google.android.material.navigation.NavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityMainBinding
    private var drawerIconTint: ColorStateList? = null
    private val progressoListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key in Cursos.destinos.values) atualizarIcones()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // A linha ContentRepository.carregarDados(this) foi REMOVIDA daqui.

        setSupportActionBar(binding.appBarMain.toolbar)

        val drawerLayout: DrawerLayout = binding.drawerLayout
        val navView: NavigationView = binding.navView
        val navController = findNavController(R.id.nav_host_fragment_content_main)

        appBarConfiguration = AppBarConfiguration(
            Cursos.destinos.keys + setOf(R.id.nav_inicio, R.id.nav_relatos),
            drawerLayout
        )

        setupActionBarWithNavController(navController, appBarConfiguration)

        navView.setNavigationItemSelectedListener { item ->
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
            fab.isVisible = destination.id != R.id.nav_relatos &&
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
