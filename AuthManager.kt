package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

enum class AuthSignInFailureKind {
    CANCELLED,
    NO_GOOGLE_ACCOUNT,
    PROVIDER_UNAVAILABLE,
    INTERRUPTED,
    NETWORK_ERROR,
    MISSING_CONFIGURATION,
    FIREBASE_AUTH_ERROR,
    UNKNOWN
}

class GoogleSignInException(
    val kind: AuthSignInFailureKind,
    val diagnosticCode: String? = null,
    message: String? = null,
    cause: Throwable? = null
) : Exception(message ?: cause?.message ?: kind.name, cause)

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext?.findActivity()
    else -> null
}

object AuthManager {
    private const val TAG = "AlRedLineAuth"
    private const val SILENT_SIGN_IN_TIMEOUT_MS = 3_500L

    fun authStateFlow(auth: FirebaseAuth = Firebase.auth): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    internal fun classifySignInError(error: Throwable): GoogleSignInException {
        if (error is GoogleSignInException) return error
        return when (error) {
            is GetCredentialCancellationException -> GoogleSignInException(
                kind = AuthSignInFailureKind.CANCELLED,
                diagnosticCode = "CREDENTIAL_CANCELLED",
                cause = error
            )
            is NoCredentialException -> GoogleSignInException(
                kind = AuthSignInFailureKind.NO_GOOGLE_ACCOUNT,
                diagnosticCode = "NO_GOOGLE_CREDENTIAL",
                cause = error
            )
            is GetCredentialProviderConfigurationException,
            is GetCredentialUnsupportedException -> GoogleSignInException(
                kind = AuthSignInFailureKind.PROVIDER_UNAVAILABLE,
                diagnosticCode = error.javaClass.simpleName,
                cause = error
            )
            is GetCredentialInterruptedException -> GoogleSignInException(
                kind = AuthSignInFailureKind.INTERRUPTED,
                diagnosticCode = "CREDENTIAL_INTERRUPTED",
                cause = error
            )
            is FirebaseNetworkException,
            is IOException -> GoogleSignInException(
                kind = AuthSignInFailureKind.NETWORK_ERROR,
                diagnosticCode = "NETWORK_UNAVAILABLE",
                cause = error
            )
            is FirebaseAuthException -> GoogleSignInException(
                kind = AuthSignInFailureKind.FIREBASE_AUTH_ERROR,
                diagnosticCode = error.errorCode,
                cause = error
            )
            is GetCredentialException -> {
                val msg = error.message.orEmpty().lowercase()
                val kind = when {
                    "network" in msg || "timeout" in msg || "internet" in msg -> AuthSignInFailureKind.NETWORK_ERROR
                    "no credential" in msg || "no account" in msg -> AuthSignInFailureKind.NO_GOOGLE_ACCOUNT
                    "play services" in msg || "provider" in msg || "unsupported" in msg -> AuthSignInFailureKind.PROVIDER_UNAVAILABLE
                    "cancel" in msg -> AuthSignInFailureKind.CANCELLED
                    else -> AuthSignInFailureKind.UNKNOWN
                }
                GoogleSignInException(
                    kind = kind,
                    diagnosticCode = error.type,
                    cause = error
                )
            }
            else -> GoogleSignInException(
                kind = AuthSignInFailureKind.UNKNOWN,
                diagnosticCode = error.javaClass.simpleName,
                cause = error
            )
        }
    }

    private fun resolveWebClientId(context: Context): String? {
        val raw = runCatching { context.getString(R.string.default_web_client_id) }
            .getOrNull()
            ?.trim()
            .orEmpty()
        return raw.takeIf { it.isNotBlank() && it.contains(".apps.googleusercontent.com") }
    }

    /**
     * Silent auto-sign-in attempt for returning users using [GetGoogleIdOption]
     * in a dedicated single-option [GetCredentialRequest].
     * Bounded by a strict timeout so startup never stalls or blocks interactive login.
     */
    suspend fun attemptAutoSignIn(
        context: Context,
        auth: FirebaseAuth = Firebase.auth
    ): FirebaseUser? {
        if (auth.currentUser != null) return auth.currentUser
        val activity = context.findActivity() ?: run {
            Log.w(TAG, "Skipping silent Google sign-in: no hosting Activity found.")
            return null
        }
        val webClientId = resolveWebClientId(activity) ?: run {
            Log.w(TAG, "Skipping silent Google sign-in: default_web_client_id unavailable.")
            return null
        }
        return withTimeoutOrNull(SILENT_SIGN_IN_TIMEOUT_MS) {
            try {
                val credentialManager = CredentialManager.create(activity)
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(true)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(true)
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                val result = credentialManager.getCredential(activity, request)
                val credential = result.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val tokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val firebaseCred = GoogleAuthProvider.getCredential(tokenCredential.idToken, null)
                    auth.signInWithCredential(firebaseCred).await().user
                } else {
                    null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: NoCredentialException) {
                Log.i(TAG, "No authorized Google account cached for silent sign-in.")
                null
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Silent Google sign-in dismissed by user.")
                null
            } catch (e: Exception) {
                Log.w(TAG, "Silent Google sign-in unavailable: ${e.message}")
                null
            }
        }
    }

    /**
     * Interactive Google Sign-In flow invoked by explicit user tap using [GetSignInWithGoogleOption]
     * in a dedicated single-option [GetCredentialRequest], with an Activity-bound fallback to
     * [GetGoogleIdOption] (filterByAuthorizedAccounts = false) when Play Services reports
     * [NoCredentialException] or [GetCredentialUnsupportedException].
     */
    suspend fun signInWithGoogleInteractive(
        context: Context,
        auth: FirebaseAuth = Firebase.auth
    ): Result<FirebaseUser> {
        val activity = context.findActivity()
            ?: return Result.failure(
                GoogleSignInException(
                    kind = AuthSignInFailureKind.MISSING_CONFIGURATION,
                    diagnosticCode = "MISSING_ACTIVITY_HOST",
                    message = "Unable to resolve hosting Activity for Google Sign-In."
                )
            )

        val webClientId = resolveWebClientId(activity)
            ?: return Result.failure(
                GoogleSignInException(
                    kind = AuthSignInFailureKind.MISSING_CONFIGURATION,
                    diagnosticCode = "MISSING_WEB_CLIENT_ID",
                    message = "default_web_client_id is missing or invalid in google-services.json."
                )
            )

        return try {
            val credentialManager = CredentialManager.create(activity)
            val result = try {
                val signInOption = GetSignInWithGoogleOption.Builder(webClientId)
                    .build()
                val primaryRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
                credentialManager.getCredential(activity, primaryRequest)
            } catch (primaryErr: Exception) {
                if (primaryErr is CancellationException) {
                    throw primaryErr
                }
                if (primaryErr is NoCredentialException || primaryErr is GetCredentialUnsupportedException) {
                    Log.i(TAG, "Primary Sign-In with Google returned ${primaryErr.javaClass.simpleName}; attempting GetGoogleIdOption account picker.")
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(webClientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    credentialManager.getCredential(activity, fallbackRequest)
                } else {
                    throw primaryErr
                }
            }

            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val firebaseCred = GoogleAuthProvider.getCredential(googleIdToken, null)
                val authResult = auth.signInWithCredential(firebaseCred).await()
                val user = authResult.user
                    ?: return Result.failure(
                        GoogleSignInException(
                            kind = AuthSignInFailureKind.FIREBASE_AUTH_ERROR,
                            diagnosticCode = "NULL_FIREBASE_USER",
                            message = "Firebase Auth returned null user."
                        )
                    )
                Log.i(TAG, "Google Sign-In succeeded for uid=${user.uid}")
                Result.success(user)
            } else {
                Result.failure(
                    GoogleSignInException(
                        kind = AuthSignInFailureKind.UNKNOWN,
                        diagnosticCode = "UNEXPECTED_CREDENTIAL_TYPE",
                        message = "Unexpected credential type: ${credential.type}"
                    )
                )
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled (type=${e.type}, msg=${e.message}).", e)
            Result.failure(classifySignInError(e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val classified = classifySignInError(e)
            Log.e(TAG, "Google Sign-In failed (kind=${classified.kind}, code=${classified.diagnosticCode}): ${e.message}", e)
            Result.failure(classified)
        }
    }

    /**
     * Tears down Firebase Auth session and clears Credential Manager state inside [NonCancellable].
     */
    suspend fun signOut(
        context: Context,
        auth: FirebaseAuth = Firebase.auth
    ) = withContext(NonCancellable) {
        try {
            CredentialManager.create(context.applicationContext)
                .clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(TAG, "Credential state clear warning during sign-out: ${e.message}")
        } finally {
            runCatching { auth.signOut() }
        }
    }
}
