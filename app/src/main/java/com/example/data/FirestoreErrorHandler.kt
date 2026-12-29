package com.example.data

import android.util.Log
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun friendlyAppErrorMessage(
    error: Throwable?,
    fallback: String = "Something went wrong. Please try again."
): String {
    if (error == null) return fallback
    val causes = generateSequence(error) { it.cause }.toList()
    val firestoreError = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    if (firestoreError != null) {
        return when (firestoreError.code) {
            FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                "Data sync needs an index or precondition refresh. Please try again in a moment."
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Access denied for this action. Make sure you are signed in with the right account."
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Connection unavailable right now. Please check your internet and try again."
            FirebaseFirestoreException.Code.NOT_FOUND ->
                "That item is no longer available."
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                "Service limit reached temporarily. Please try again shortly."
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Please sign in with Google to continue."
            else -> {
                val raw = firestoreError.localizedMessage?.trim().orEmpty()
                if (raw.isBlank() || Regex("""^\s*-?\d+\s*$""").matches(raw) || raw.equals("code 9", ignoreCase = true)) {
                    fallback
                } else {
                    raw
                }
            }
        }
    }

    val causeMsgs = causes.mapNotNull {
        it.localizedMessage?.trim()?.takeIf(String::isNotBlank)
            ?: it.message?.trim()?.takeIf(String::isNotBlank)
    }
    val rawMsg = causeMsgs.lastOrNull() ?: causeMsgs.firstOrNull() ?: ""
    val lowerAll = causeMsgs.joinToString(" | ").lowercase()
    val lower = rawMsg.lowercase()
    return when {
        "failed_precondition" in lowerAll || "requires an index" in lowerAll ->
            "Data sync needs an index or precondition refresh. Please try again in a moment."
        "permission_denied" in lowerAll ->
            "Access denied for this action. Please sign in and try again."
        lower == "code 9" || lower == "error 9" || lower == "status code 9" ->
            fallback
        Regex("""^\s*-?\d+\s*$""").matches(rawMsg) ->
            fallback
        rawMsg.isBlank() -> fallback
        else -> rawMsg
    }
}

fun friendlyAuthErrorMessage(
    error: Throwable?,
    fallback: String = "Google Sign-In could not complete. Please try again."
): String {
    if (error == null) return fallback
    val causes = generateSequence(error) { it.cause }.toList()
    val credError = causes.filterIsInstance<GetCredentialException>().firstOrNull()
    val causeMsgs = causes.mapNotNull {
        it.localizedMessage?.trim()?.takeIf(String::isNotBlank)
            ?: it.message?.trim()?.takeIf(String::isNotBlank)
    }
    val rawMsg = causeMsgs.lastOrNull() ?: causeMsgs.firstOrNull() ?: ""
    val lowerAll = causeMsgs.joinToString(" | ").lowercase()
    return when {
        credError is NoCredentialException ->
            "No Google account is signed in on this device yet. Add a Google account in device Settings and try again."
        credError is GetCredentialUnsupportedException ||
            credError is GetCredentialProviderConfigurationException ->
            "Google Sign-In services need updating on this device. Please update Google Play services and try again."
        "service_invalid" in lowerAll ||
            (Regex("""\b9\b""").containsMatchIn(lowerAll) &&
                ("play" in lowerAll || "service" in lowerAll || "api" in lowerAll || "code" in lowerAll || "status" in lowerAll)) ||
            rawMsg.trim() == "9" ||
            lowerAll.startsWith("9:") ->
            "Google Play services verification failed (Error 9). Please update Google Play services or check your device Google account and try again."
        "network" in lowerAll || "unavailable" in lowerAll || "timeout" in lowerAll ->
            "Network unavailable during Google Sign-In. Check your connection and try again."
        else -> friendlyAppErrorMessage(error, fallback)
    }
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}
