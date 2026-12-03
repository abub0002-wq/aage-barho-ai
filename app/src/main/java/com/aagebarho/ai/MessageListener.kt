
package com.aagebarho.ai

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MessageListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return

        val packageName = sbn.packageName

        if (packageName != "com.whatsapp" &&
            packageName != "com.google.android.gm") return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val message = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""

        if (message.isBlank()) return

        thread {
            var connection: HttpURLConnection? = null

            try {
                val url = URL("http://127.0.0.1:3000/notify")
                connection = url.openConnection() as HttpURLConnection

                connection.requestMethod = "POST"
                connection.connectTimeout = 10000
                connection.readTimeout = 15000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")

                val data = JSONObject()
                    .put("packageName", packageName)
                    .put("title", title)
                    .put("message", message)

                connection.outputStream.use {
                    it.write(data.toString().toByteArray(Charsets.UTF_8))
                }

                val response = connection.inputStream.bufferedReader().use {
                    it.readText()
                }

                val reply = JSONObject(response).optString(
                    "reply",
                    "AAGE BARHO AI ne aapka message receive kar liya."
                )

                showResult(reply)

            } catch (e: Exception) {
                android.util.Log.e("AAGE_BARHO", "Notification error", e)
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun showResult(message: String) {
        val channelId = "aage_barho_messages"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val systemManager =
                getSystemService(NOTIFICATION_SERVICE) as NotificationManager

            val channel = NotificationChannel(
                channelId,
                "AAGE BARHO AI",
                NotificationManager.IMPORTANCE_DEFAULT
            )

            systemManager.createNotificationChannel(channel)
        }

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
        } else {
            Notification.Builder(this)
        }
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("AAGE BARHO AI")
            .setContentText(message)
            .setStyle(Notification.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(this)
            .notify(System.currentTimeMillis().toInt(), notification)
    }
}
