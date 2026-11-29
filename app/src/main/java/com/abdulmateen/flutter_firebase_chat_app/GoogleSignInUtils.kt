package com.abdulmateen.flutter_firebase_chat_app

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.result.ActivityResult
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialOption
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class GoogleSignInUtils {

    companion object {
        fun doGoogleSignIn(
            context: Context,
            scope: CoroutineScope,
            launcher: ManagedActivityResultLauncher<Intent, ActivityResult>?,
            login: (String) -> Unit
        ) {
            val credentialManager = CredentialManager.create(context)

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(getCredentialOptions(context))
                .build()

            scope.launch {
                try {
                    val result = credentialManager.getCredential(context, request)
                    when (val credential = result.credential) {
                        is CustomCredential -> {
                            if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                                val googleTokenId = googleIdTokenCredential.idToken
                                val authCredential = GoogleAuthProvider.getCredential(googleTokenId, null)
                                Log.d("GoogleSignInUtils", "Google ID Token: $googleTokenId")

                                val user = FirebaseAuth.getInstance().signInWithCredential(authCredential).await().user
                                user?.let { data ->
                                    login("Signed in successfully: ${data.displayName ?: data.email}")
                                } ?: run {
                                    login("Sign in failed: User is null")
                                }
                            }
                        }
                        else -> {
                            Log.e("GoogleSignInUtils", "Unexpected credential type: ${credential.type}")
                        }
                    }
                } catch (e: GetCredentialCancellationException) {
                    Log.d("GoogleSignInUtils", "User cancelled Google Sign-In sheet")
                } catch (e: NoCredentialException) {
                    e.printStackTrace()
                    launcher?.launch(getIntent())
                } catch (e: GetCredentialException) {
                    e.printStackTrace()
                    Log.e("GoogleSignInUtils", e.localizedMessage ?: "Exception occurred during Google Sign-In")
                } catch (e: Exception) {
                    e.printStackTrace()
                    Log.e("GoogleSignInUtils", e.localizedMessage ?: "Firebase Sign-In Exception")
                }
            }
        }

        private fun getIntent(): Intent {
            return Intent(Settings.ACTION_ADD_ACCOUNT).apply {
                putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
            }
        }

        private fun getCredentialOptions(context: Context): CredentialOption {
            return GetGoogleIdOption.Builder()
                .setAutoSelectEnabled(false)
                .setServerClientId("558831526020-3ptqsbd2pq4o315fnnn0nkdtmtclbd27.apps.googleusercontent.com")
                .setFilterByAuthorizedAccounts(false)
                .build()
        }
    }
}
