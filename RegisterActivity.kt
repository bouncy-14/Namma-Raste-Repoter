package com.nammaraste.reporter.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.nammaraste.reporter.R
import com.nammaraste.reporter.data.AuthService
import com.nammaraste.reporter.databinding.ActivityRegisterBinding
import com.nammaraste.reporter.model.UserProfile

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val authService = AuthService()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRoleSpinner()
        binding.registerButton.setOnClickListener { registerUser() }
        binding.goToLoginButton.setOnClickListener { finish() }
    }

    private fun setupRoleSpinner() {
        ArrayAdapter.createFromResource(
            this,
            R.array.account_roles,
            android.R.layout.simple_spinner_item
        ).also { adapter ->
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.roleSpinner.adapter = adapter
        }
    }

    private fun registerUser() {
        val username = binding.usernameInput.text?.toString().orEmpty().trim()
        val email = binding.emailInput.text?.toString().orEmpty().trim()
        val password = binding.passwordInput.text?.toString().orEmpty().trim()
        val confirmPassword = binding.confirmPasswordInput.text?.toString().orEmpty().trim()
        val role = binding.roleSpinner.selectedItem?.toString().orEmpty().lowercase()

        when {
            username.isBlank() -> showMessage("Enter a username.")
            email.isBlank() -> showMessage("Enter your email.")
            password.length < 6 -> showMessage("Password must be at least 6 characters.")
            password != confirmPassword -> showMessage("Passwords do not match.")
            else -> {
                setLoading(true)
                authService.registerUser(
                    username = username,
                    email = email,
                    password = password,
                    role = role,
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
        binding.registerButton.isEnabled = !isLoading
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
