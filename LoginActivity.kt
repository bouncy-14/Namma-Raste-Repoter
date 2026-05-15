package com.nammaraste.reporter.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.nammaraste.reporter.data.AuthService
import com.nammaraste.reporter.databinding.ActivityLoginBinding
import com.nammaraste.reporter.model.UserProfile

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val authService = AuthService()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.loginButton.setOnClickListener { loginUser() }
        binding.goToRegisterButton.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun loginUser() {
        val email = binding.emailInput.text?.toString().orEmpty().trim()
        val password = binding.passwordInput.text?.toString().orEmpty().trim()

        when {
            email.isBlank() -> showMessage("Enter your email.")
            password.isBlank() -> showMessage("Enter your password.")
            else -> {
                setLoading(true)
                authService.loginUser(
                    email = email,
                    password = password,
                    onSuccess = { profile ->
                        setLoading(false)
                        openHome(profile)
                    },
                    onError = { error ->
                        setLoading(false)
                        showMessage(error)
                    }
                )
            }
        }
    }

    private fun openHome(profile: UserProfile) {
        val target = if (profile.role == "admin") {
            AdminDashboardActivity::class.java
        } else {
            MainActivity::class.java
        }

        startActivity(Intent(this, target))
        finishAffinity()
    }

    private fun setLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.loginButton.isEnabled = !isLoading
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
