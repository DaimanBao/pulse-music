package com.example.domain.repository

import com.google.firebase.auth.FirebaseUser

interface AuthRepository {
    suspend fun signInWithGoogle(idToken: String): Result<FirebaseUser?>
    fun signOut()
    fun getCurrentUser(): FirebaseUser?
    fun isLoggedIn(): Boolean
}
