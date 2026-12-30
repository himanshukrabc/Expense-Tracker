package com.example.expensetracker

import android.util.Base64
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.expensetracker.data.*
import com.example.expensetracker.email.*
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class GmailApiTest {
    private fun encoded(s: String) = Base64.encodeToString(s.toByteArray(),Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    @Test fun fullMimeImportHandlesHtmlPaginationAndIdempotencyWithoutAttachments() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context,ExpenseDatabase::class.java).build()
        val stamp = LocalDate.of(2026,11,5).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val body = "Rs.100.00 spent on your SBI Credit Card ending 1234 at EXAMPLE STORE on 05/11/26."
        val requests = mutableListOf<String>()
        val api = GmailApi("synthetic-token",GmailTransport { path,_ ->
            requests += path
            when {
                path == "profile" -> JSONObject("{\"emailAddress\":\"test@example.com\"}")
                path.startsWith("messages?") -> if(path.contains("pageToken=")) JSONObject("{\"messages\":[{\"id\":\"m2\"}]}")
                    else JSONObject("{\"messages\":[{\"id\":\"m1\"}],\"nextPageToken\":\"page2\"}")
                else -> JSONObject().put("internalDate",stamp.toString()).put("payload", JSONObject()
                    .put("headers",org.json.JSONArray().put(JSONObject().put("name","From").put("value",CardEmailParser.SENDER))
                        .put(JSONObject().put("name","Subject").put("value","Transaction Alert for SBI Card")))
                    .put("parts",org.json.JSONArray()
                        .put(JSONObject().put("mimeType","text/html").put("body",JSONObject().put("data",encoded("<p>$body</p><img src='https://example.com/tracking'>"))))
                        .put(JSONObject().put("mimeType","text/plain").put("filename","unrelated.txt").put("body",JSONObject().put("data",encoded("attachment must not be parsed"))))))
            }
        })
        try {
            assertEquals("test@example.com",api.mailbox())
            val first = GmailSync.run(api,db,api.mailbox(),stamp-1,stamp+1000)
            assertEquals(2,first.imported);assertEquals(0,first.duplicates)
            val again = GmailSync.run(api,db,api.mailbox(),stamp-1,stamp+1000)
            assertEquals(0,again.imported);assertEquals(2,again.skipped)
            assertEquals(2,db.transactions().snapshot().size)
            assertTrue(requests.any { it.contains("pageToken=page2") })
            assertTrue(requests.filter { it.startsWith("messages?") }.all { it.contains("from%3Aonlinesbicard%40sbicard.com") })
        } finally { db.close() }
    }
}
