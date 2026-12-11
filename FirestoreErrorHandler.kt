package com.example.data.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
    CREATE, UPDATE, DELETE, LIST, GET, WRITE
}

fun handleFirestoreError(
    error: Exception,
    operationType: OperationType,
    path: String?,
    auth: FirebaseAuth = Firebase.auth
) {
    val user = auth.currentUser
    val providerArray = JSONArray().apply {
        user?.providerData?.forEach { info ->
            put(
                JSONObject().apply {
                    put("providerId", info.providerId)
                    put("displayName", info.displayName ?: JSONObject.NULL)
                    put("email", info.email ?: JSONObject.NULL)
                    put("photoUrl", info.photoUrl?.toString() ?: JSONObject.NULL)
                }
            )
        }
    }
    val errInfo = JSONObject().apply {
        put("error", error.message ?: error.toString())
        put("operationType", operationType.name.lowercase())
        put("path", path ?: JSONObject.NULL)
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid ?: JSONObject.NULL)
                put("email", user?.email ?: JSONObject.NULL)
                put("emailVerified", user?.isEmailVerified ?: false)
                put("isAnonymous", user?.isAnonymous ?: false)
                put("tenantId", user?.tenantId ?: JSONObject.NULL)
                put("providerInfo", providerArray)
            }
        )
    }
    Log.e("FirestoreError", "Firestore Error: $errInfo", error)
}

/**
 * Unwraps nested CancellationException causes to inspect if a Firestore snapshot flow
 * failed due to a [FirebaseFirestoreException] (e.g. PERMISSION_DENIED).
 */
fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
    var cause: Throwable? = error
    while (cause != null) {
        if (cause is FirebaseFirestoreException) return cause
        cause = cause.cause
    }
    return null
}

fun isRealCancellation(error: Throwable): Boolean {
    return error is CancellationException && unwrapFirestoreException(error) == null
}
