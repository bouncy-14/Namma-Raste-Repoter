package com.nammaraste.reporter.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.nammaraste.reporter.data.AuthService
import com.nammaraste.reporter.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val authService = AuthService()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.reportIssueButton.setOnClickListener {
            startActivity(Intent(this, CaptureActivity::class.java))
        }

        binding.viewReportsButton.setOnClickListener {
            startActivity(Intent(this, StatusActivity::class.java))
        }

        binding.logoutButton.setOnClickListener {
            authService.logout()
            startActivity(Intent(this, LoginActivity::class.java))
            finishAffinity()
        }
    }

    override fun onStart() {
        super.onStart()
        if (!authService.isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        authService.fetchCurrentUserProfile(
            onSuccess = { profile ->
                if (profile.role == "admin") {
                    startActivity(Intent(this, AdminDashboardActivity::class.java))
                    finish()
                } else {
                    binding.subtitleText.text = "Welcome ${profile.username}. ${getString(com.nammaraste.reporter.R.string.main_subtitle)}"
                }
            },
            onError = { error ->
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
                authService.logout()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        )
    }
}
