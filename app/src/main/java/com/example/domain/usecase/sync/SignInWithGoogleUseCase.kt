package com.example.domain.usecase.sync

import com.example.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseUser

class SignInWithGoogleUseCase(private val authRepository: AuthRepository) {
    suspend operator fun invoke(idToken: String): Result<FirebaseUser?> {
        return authRepository.signInWithGoogle(idToken)
    }
}
