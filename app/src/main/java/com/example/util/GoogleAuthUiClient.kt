package com.example.util

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.example.data.repository.UserData
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

class GoogleAuthUiClient(
    private val context: Context,
) {
    private val auth = FirebaseAuth.getInstance()
    private val credentialManager = CredentialManager.create(context)

    suspend fun signIn(activityContext: Context): Result<UserData?> {
        return try {
            val serverClientId = context.getString(com.example.R.string.default_web_client_id)
            if (serverClientId.contains("YOUR_WEB_CLIENT_ID")) {
                return Result.failure(Exception("Configuração incompleta: O Web Client ID do Firebase não foi definido no strings.xml ou google-services.json."))
            }

            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(filterByAuthorizedAccounts = false)
                .setServerClientId(serverClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(activityContext, request)
            val credential = result.credential

            if (credential is GoogleIdTokenCredential) {
                val firebaseCredential = GoogleAuthProvider.getCredential(credential.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCredential).await()
                
                Result.success(
                    authResult.user?.let {
                        UserData(
                            userId = it.uid,
                            username = it.displayName,
                            profilePictureUrl = it.photoUrl?.toString(),
                            email = it.email
                        )
                    }
                )
            } else {
                Result.failure(Exception("Credencial inválida"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Falha no login com Google: ${e.localizedMessage ?: e.message}", e))
        }
    }

    suspend fun signOut() {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
            auth.signOut()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
