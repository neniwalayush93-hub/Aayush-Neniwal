package com.example.data.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        null
    }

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

object InputSanitizer {
    private val htmlTagRegex = Regex("<[^>]*>")
    private val safeIdRegex = Regex("[^a-zA-Z0-9_\\-]")

    fun sanitizePlainText(input: String): String =
        input.replace(htmlTagRegex, "").trim()

    fun isSafeHttpsUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        if (!trimmed.startsWith("https://", ignoreCase = false)) return false
        val lower = trimmed.lowercase()
        if (lower.contains("javascript:") || lower.contains("data:") || lower.contains("vbscript:")) {
            return false
        }
        val hostPart = trimmed.removePrefix("https://").substringBefore("/").substringBefore(":")
        if (hostPart.isBlank() || hostPart == "localhost" || hostPart == "127.0.0.1") {
            return false
        }
        return true
    }

    fun toSafeDocumentId(raw: String): String =
        raw.replace(safeIdRegex, "_").take(128)
}
