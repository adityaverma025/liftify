package com.adityaverma.liftify.auth.presentation

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.adityaverma.liftify.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class GoogleSignInHelper(
    private val context: Context,
    private val coroutineScope: CoroutineScope
) {
    private val TAG = "GoogleSignInHelper"
    private val credentialManager = CredentialManager.create(context)

    fun signIn(
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(context.getString(R.string.default_web_client_id))
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        coroutineScope.launch {
            try {
                Log.d(TAG, "Starting Credential Manager getCredential request")
                val result = credentialManager.getCredential(
                    context = context,
                    request = request
                )
                handleSignIn(result, onSuccess, onError)
            } catch (e: GetCredentialCancellationException) {
                Log.d(TAG, "Sign-In cancelled by user")
                onError("Request cancelled by Liftify") // Using existing error string for consistency if desired, or "User cancelled"
            } catch (e: GetCredentialException) {
                Log.e(TAG, "Credential Manager error: ${e.javaClass.simpleName}", e)
                onError(e.message ?: "Sign-In failed")
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error during Sign-In: ${e.javaClass.simpleName}", e)
                onError(e.message ?: "An unexpected error occurred")
            }
        }
    }

    private fun handleSignIn(
        result: GetCredentialResponse,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val credential = result.credential
        Log.d(TAG, "Received credential type: ${credential.type}")

        when {
            credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL -> {
                try {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val idToken = googleIdTokenCredential.idToken
                    Log.d(TAG, "Successfully extracted Google ID Token")
                    onSuccess(idToken)
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing GoogleIdTokenCredential", e)
                    onError("Failed to parse Google credentials")
                }
            }
            credential is GoogleIdTokenCredential -> {
                val idToken = credential.idToken
                Log.d(TAG, "Successfully received GoogleIdTokenCredential")
                onSuccess(idToken)
            }
            else -> {
                Log.e(TAG, "Unexpected credential type: ${credential.type}")
                onError("Unexpected credential type")
            }
        }
    }

    fun signOut() {
        coroutineScope.launch {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        }
    }
}
