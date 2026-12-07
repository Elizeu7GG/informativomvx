package com.example.defsadigital

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.defsadigital.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.loginButton.setOnClickListener {
            val email = binding.emailInput.text.toString().trim()
            val password = binding.passwordInput.text.toString()

            if (email.equals(Credenciais.EMAIL, ignoreCase = true) &&
                Credenciais.confere(this, password)
            ) {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                binding.passwordField.error = getString(R.string.login_invalid_credentials)
            }
        }
    }
}
