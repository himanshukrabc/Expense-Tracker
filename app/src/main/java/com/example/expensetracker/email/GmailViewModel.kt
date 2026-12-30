package com.example.expensetracker.email

import android.app.Application
import android.app.PendingIntent
import android.accounts.Account
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.*
import com.google.android.gms.auth.api.identity.*
import com.google.android.gms.common.api.Scope
import com.google.android.gms.common.api.ApiException
import com.example.expensetracker.data.ExpenseDatabase
import kotlinx.coroutines.*
import java.time.LocalDate
import java.time.ZoneId

class GmailViewModel(application: Application): AndroidViewModel(application) {
    companion object { const val SCOPE = "https://www.googleapis.com/auth/gmail.readonly" }
    private val prefs = application.getSharedPreferences("gmail",0)
    private val auth = Identity.getAuthorizationClient(application)
    var mailbox by mutableStateOf(prefs.getString("mailbox","").orEmpty()); private set
    var startDate by mutableStateOf(prefs.getString("startDate",null) ?: LocalDate.now().minusDays(30).toString()); private set
    var status by mutableStateOf(prefs.getString("summary","").orEmpty()); private set
    var busy by mutableStateOf(false); private set
    var resolution by mutableStateOf<PendingIntent?>(null); private set
    private var importing = false
    fun date(value: LocalDate) { startDate = minOf(value,LocalDate.now()).toString(); prefs.edit().putString("startDate",startDate).apply() }
    fun authorize(import: Boolean) {
        if(busy) return
        busy = true; importing = import; status = "Connecting…"
        val request = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(SCOPE)))
        if(mailbox.isNotBlank()) request.setAccount(Account(mailbox,"com.google"))
        auth.authorize(request.build()).addOnSuccessListener { result ->
            if(result.hasResolution()) resolution = result.pendingIntent else authorized(result)
        }.addOnFailureListener { error -> authFailed(error) }
    }
    fun consumedResolution() { resolution = null }
    fun result(intent: android.content.Intent?) {
        if(intent == null) { canceled(); return }
        try { authorized(auth.getAuthorizationResultFromIntent(intent)) } catch(e: ApiException) { authFailed(e) }
    }
    fun canceled() { busy = false; resolution = null; status = "Gmail connection canceled." }
    private fun authFailed(error: Exception) {
        busy = false; resolution = null
        status = if(error is ApiException && error.statusCode == 10) "Gmail setup required. Open Setup to register this app in Google Cloud."
            else "Google couldn't authorize Gmail. Check Setup, Google Play services, and your connection."
    }
    private fun authorized(result: AuthorizationResult) {
        val token = result.accessToken
        if(token.isNullOrBlank() || SCOPE !in result.grantedScopes) {
            busy = false; status = "Read-only Gmail access wasn't granted."; return
        }
        viewModelScope.launch {
            try {
                val api = GmailApi(token)
                val address = withContext(Dispatchers.IO) { api.mailbox() }
                mailbox = address; prefs.edit().putString("mailbox",address).apply()
                if(importing) {
                    val since = LocalDate.parse(startDate).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val summary = withContext(Dispatchers.IO) {
                        GmailSync.run(api,ExpenseDatabase.get(getApplication()),address,since,System.currentTimeMillis()) { count ->
                            withContext(Dispatchers.Main) { status = "Reading alerts · $count checked" }
                        }
                    }
                    status = summary.text(); prefs.edit().putString("summary",status).apply()
                } else status = "Connected. Choose a start date and import."
            } catch(e: CancellationException) { throw e
            } catch(e: GmailHttpException) {
                if(e.code == 401) {
                    auth.clearToken(ClearTokenRequest.builder().setToken(token).build())
                    status = "Gmail access expired. Tap Import emails to reconnect."
                } else status = when(e.code) {
                    403 -> "Gmail access unavailable. Check Gmail API setup and consent permissions."
                    429 -> "Gmail is temporarily limiting requests. Retry shortly; saved imports won't repeat."
                    else -> "Gmail import stopped. Saved imports are kept; retry to continue."
                }
            } catch(_: Exception) { status = "Gmail import stopped. Check your connection and retry; saved imports are kept."
            } finally { busy = false }
        }
    }
    fun disconnect() {
        if(busy || mailbox.isBlank()) return
        busy = true
        auth.revokeAccess(RevokeAccessRequest.builder().setAccount(Account(mailbox,"com.google")).setScopes(listOf(Scope(SCOPE))).build())
            .addOnSuccessListener {
                prefs.edit().remove("mailbox").remove("summary").apply()
                mailbox = ""; status = "Gmail disconnected. Imported transactions are kept."; busy = false
            }.addOnFailureListener { status = "Couldn't disconnect Gmail. Check your connection and retry."; busy = false }
    }
}
