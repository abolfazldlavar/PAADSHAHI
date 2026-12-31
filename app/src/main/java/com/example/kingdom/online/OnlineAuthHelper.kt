package com.example.kingdom.online

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.example.ui.theme.AlertRed
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ObsidianWood
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.StoneBorder
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

suspend fun signInWithGoogleCredentialManager(context: Context): Result<String> {
    val activity = context.findActivity()
        ?: return Result.failure(IllegalStateException("صفحه فعال برای ورود با گوگل یافت نشد."))
    return try {
        val serverClientId = context.getString(R.string.default_web_client_id)
        val credentialManager = CredentialManager.create(context)
        val googleOption = GetSignInWithGoogleOption.Builder(serverClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleOption)
            .build()
        val result = credentialManager.getCredential(activity, request)
        val cred = result.credential
        if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
            val authCred = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = Firebase.auth.signInWithCredential(authCred).await()
            val uid = authResult.user?.uid
                ?: return Result.failure(IllegalStateException("دریافت شناسه حساب گوگل ناموفق بود."))
            Result.success(uid)
        } else {
            Result.failure(IllegalStateException("نوع اعتبارنامه دریافتی پشتیبانی نمی‌شود."))
        }
    } catch (_: GetCredentialCancellationException) {
        Result.failure(IllegalStateException("ورود با گوگل لغو شد."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialException) {
        Result.failure(IllegalStateException("خطا در ورود با گوگل: ${e.localizedMessage ?: "نامشخص"}"))
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun signOutGoogleSafely(context: Context) {
    withContext(NonCancellable) {
        runCatching { Firebase.auth.signOut() }
        withContext(Dispatchers.Main) {
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }
}

@Composable
fun GoogleSignInCard(
    busy: Boolean,
    errorFa: String?,
    onSignInClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianWood.copy(alpha = 0.85f),
        border = BorderStroke(1.2.dp, RoyalGold),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                Icons.Filled.Public,
                contentDescription = "بخش آنلاین پادشاهی",
                tint = BrightGold,
                modifier = Modifier.size(42.dp),
            )
            Text(
                "ورود به دنیای آنلاین پادشاهی",
                style = MaterialTheme.typography.titleMedium,
                color = BrightGold,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                "تمام حالت‌های آفلاین بدون ورود قابل بازی هستند. برای ذخیره ابری، رتبه‌بندی جهانی، اتحادها، چت، کمک منابع، جنگ اتحادها و فتح قلمروها با حساب گوگل وارد شوید.",
                style = MaterialTheme.typography.bodySmall,
                color = ParchmentMuted,
                textAlign = TextAlign.Center,
            )
            if (errorFa != null) {
                Surface(
                    color = AlertRed.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        errorFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = ParchmentCream,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            Button(
                onClick = onSignInClick,
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ObsidianWood),
                border = BorderStroke(1.dp, BrightGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("google_sign_in_button"),
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        color = ObsidianWood,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("در حال اتصال...", fontWeight = FontWeight.Bold)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ورود با حساب گوگل", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
