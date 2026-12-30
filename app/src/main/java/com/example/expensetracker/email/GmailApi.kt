package com.example.expensetracker.email

import android.text.Html
import android.util.Base64
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection
import java.io.IOException
import java.io.ByteArrayOutputStream

class GmailHttpException(val code: Int): IOException("Gmail request failed ($code)")
fun interface GmailTransport { fun get(path: String, token: String): JSONObject }
object GmailHttpsTransport: GmailTransport {
    override fun get(path: String, token: String): JSONObject {
        val connection = URL("https://gmail.googleapis.com/gmail/v1/users/me/$path").openConnection() as HttpsURLConnection
        try {
            connection.requestMethod = "GET"
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 15000; connection.readTimeout = 20000
            connection.setRequestProperty("Authorization","Bearer $token")
            if(connection.responseCode != 200) throw GmailHttpException(connection.responseCode)
            val bytes = connection.inputStream.use { input ->
                val output = ByteArrayOutputStream(); val buffer = ByteArray(8192)
                while(true) {
                    val count = input.read(buffer); if(count < 0) break
                    if(output.size() + count > 4*1024*1024) throw IOException("Email response too large")
                    output.write(buffer,0,count)
                }
                output.toByteArray()
            }
            return JSONObject(String(bytes,Charsets.UTF_8))
        } finally { connection.disconnect() }
    }
}
data class GmailPage(val ids: List<String>, val next: String?)
class GmailApi(private val token: String, private val transport: GmailTransport = GmailHttpsTransport) {
    private fun encode(value: String) = URLEncoder.encode(value,"UTF-8")
    fun mailbox(): String = transport.get("profile",token).getString("emailAddress").also { require('@' in it) }
    fun list(since: Long, until: Long, next: String? = null): GmailPage {
        val query = "from:${CardEmailParser.SENDER} subject:(\"Transaction Alert\") after:${since/1000-1} before:${until/1000+1} -in:spam -in:trash"
        val result = transport.get("messages?maxResults=100&q=${encode(query)}" + (next?.let { "&pageToken=${encode(it)}" } ?: ""),token)
        val ids = result.optJSONArray("messages")
        return GmailPage((0 until (ids?.length() ?: 0)).map { ids!!.getJSONObject(it).getString("id") },result.optString("nextPageToken").takeIf { it.isNotBlank() })
    }
    fun message(id: String): CardEmail {
        require(Regex("[a-zA-Z0-9_-]+").matches(id))
        val result = transport.get("messages/$id?format=full",token)
        val payload = result.getJSONObject("payload")
        fun header(name: String): String {
            val headers = payload.optJSONArray("headers") ?: return ""
            return (0 until headers.length()).map { headers.getJSONObject(it) }.firstOrNull { it.optString("name").equals(name,true) }?.optString("value").orEmpty()
        }
        val plain = mutableListOf<String>(); val html = mutableListOf<String>()
        fun collect(part: JSONObject) {
            if(part.optString("filename").isNotBlank()) return
            val data = part.optJSONObject("body")?.optString("data").orEmpty()
            if(data.isNotBlank()) {
                val decoded = String(Base64.decode(data,Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING),Charsets.UTF_8)
                when(part.optString("mimeType").lowercase()) {
                    "text/plain" -> plain += decoded
                    "text/html" -> html += decoded
                }
            }
            val parts = part.optJSONArray("parts")
            for(i in 0 until (parts?.length() ?: 0)) collect(parts!!.getJSONObject(i))
        }
        collect(payload)
        // Never render a WebView or fetch email images, links, tracking pixels, or attachments.
        val body = if(plain.isNotEmpty()) plain.joinToString("\n") else html.joinToString("\n") { Html.fromHtml(it,Html.FROM_HTML_MODE_LEGACY).toString() }
        return CardEmail(id,header("From"),header("Subject"),body,result.getString("internalDate").toLong())
    }
}
