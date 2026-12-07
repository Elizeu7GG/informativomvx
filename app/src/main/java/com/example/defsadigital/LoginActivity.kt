package com.example.defsadigital

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.defsadigital.databinding.ActivityLoginBinding
import com.example.defsadigital.db.UsuariosRepository

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.loginButton.setOnClickListener {
            val email = binding.emailInput.text.toString().trim()
            val password = binding.passwordInput.text.toString()

            val admin = email.equals(Credenciais.EMAIL, ignoreCase = true) &&
                Credenciais.confere(this, password)
            val usuario = if (admin) null else UsuariosRepository(this).autenticar(email, password)
            if (admin || usuario != null) {
                if (admin) Sessao.iniciarAdmin(this) else Sessao.iniciarUsuario(this, usuario!!)
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                binding.passwordField.error = "Usuário ou senha incorretos."
            }
        }
    }
}
