package com.nammaraste.reporter.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.nammaraste.reporter.model.UserProfile

class AuthService {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    fun getCurrentUserId(): String? = auth.currentUser?.uid

    fun isLoggedIn(): Boolean = auth.currentUser != null

    fun registerUser(
        username: String,
        email: String,
        password: String,
        role: String,
        onSuccess: (UserProfile) -> Unit,
        onError: (String) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val user = result.user
                val uid = user?.uid.orEmpty()
                val profile = UserProfile(
                    uid = uid,
                    username = username,
                    email = email,
                    role = role
                )

                val authProfile = UserProfileChangeRequest.Builder()
                    .setDisplayName(formatDisplayName(username, role))
                    .build()

                user?.updateProfile(authProfile)
                    ?.addOnCompleteListener {
                        saveUserProfile(profile, onSuccess)
                    }
                    ?: saveUserProfile(profile, onSuccess)
            }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Registration failed.")
            }
    }

    fun loginUser(
        email: String,
        password: String,
        onSuccess: (UserProfile) -> Unit,
        onError: (String) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val user = result.user
                val uid = user?.uid.orEmpty()
                fetchUserProfile(uid, onSuccess) {
                    if (user != null) {
                        onSuccess(user.toUserProfile())
                    } else {
                        onError("Could not load user profile.")
                    }
                }
            }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Login failed.")
            }
    }

    fun fetchCurrentUserProfile(
        onSuccess: (UserProfile) -> Unit,
        onError: (String) -> Unit
    ) {
        val user = auth.currentUser
        if (user == null) {
            onError("No logged in user found.")
            return
        }
        fetchUserProfile(user.uid, onSuccess) {
            onSuccess(user.toUserProfile())
        }
    }

    private fun fetchUserProfile(
        uid: String,
        onSuccess: (UserProfile) -> Unit,
        onError: (String) -> Unit
    ) {
        firestore.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->
                val profile = document.toObject(UserProfile::class.java)
                if (profile != null) {
                    onSuccess(profile)
                } else {
                    onError("User profile not found.")
                }
            }
            .addOnFailureListener { exception ->
                onError(exception.message ?: "Could not load user profile.")
            }
    }

    private fun saveUserProfile(
        profile: UserProfile,
        onSuccess: (UserProfile) -> Unit
    ) {
        firestore.collection("users")
            .document(profile.uid)
            .set(profile)
            .addOnCompleteListener {
                onSuccess(profile)
            }
    }

    private fun com.google.firebase.auth.FirebaseUser.toUserProfile(): UserProfile {
        val (username, role) = parseDisplayName(displayName)
        return UserProfile(
            uid = uid,
            username = username.ifBlank { email.orEmpty().substringBefore("@") },
            email = email.orEmpty(),
            role = role.ifBlank { "user" }
        )
    }

    private fun formatDisplayName(username: String, role: String): String {
        return "$username|$role"
    }

    private fun parseDisplayName(displayName: String?): Pair<String, String> {
        val parts = displayName.orEmpty().split("|", limit = 2)
        val username = parts.getOrNull(0).orEmpty()
        val role = parts.getOrNull(1).orEmpty()
        return username to role
    }

    fun logout() {
        auth.signOut()
    }
}
