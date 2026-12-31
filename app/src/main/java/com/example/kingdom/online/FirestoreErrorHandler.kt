package com.example.kingdom.online

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import org.json.JSONObject

enum class OperationType { CREATE, UPDATE, DELETE, LIST, GET, WRITE }

fun handleFirestoreError(
    error: Exception,
    operationType: OperationType,
    path: String?,
): Exception {
    val user = runCatching { Firebase.auth.currentUser }.getOrNull()
    val payload = runCatching {
        JSONObject().apply {
            put("error", error.message ?: error.javaClass.simpleName)
            put("operationType", operationType.name)
            put("path", path ?: "")
            put("uid", user?.uid ?: "")
            put("email", user?.email ?: "")
        }.toString()
    }.getOrElse { "${operationType.name} $path: ${error.message}" }
    Log.e("FirestoreError", payload, error)
    return error
}
