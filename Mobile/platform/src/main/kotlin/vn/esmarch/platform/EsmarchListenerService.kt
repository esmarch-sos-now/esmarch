package vn.esmarch.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import com.google.android.gms.wearable.*
import vn.esmarch.core.Session

class EsmarchListenerService : WearableListenerService() {
    override fun onDataChanged(events: DataEventBuffer) {
        val store = SessionStore(this)
        events.forEach { event ->
            if (event.dataItem.uri.path != WearBridge.SESSION_PATH) return@forEach
            if (event.type == DataEvent.TYPE_DELETED) return@forEach
            val raw = DataMapItem.fromDataItem(event.dataItem).dataMap.getString("session")
            val session = SessionStore.decode(raw) ?: return@forEach
            if (!session.isValid(System.currentTimeMillis())) return@forEach
            val current = store.latest()
            if (current != null && current.updatedAt > session.updatedAt) return@forEach
            store.save(session)
        }
    }

    override fun onMessageReceived(event: MessageEvent) {
        if (event.data.size > 256) return
        val id = event.data.toString(Charsets.UTF_8)
        if (!runCatching { java.util.UUID.fromString(id) }.isSuccess) return
        val preferences = SessionStore(this).preferences
        when (event.path) {
            WearBridge.SOS_PATH -> if (!WearBridge.isWatch(this)) {
                preferences.edit().putString("pending_sos", id).putLong("pending_sos_at", System.currentTimeMillis()).apply()
                val shown = notifyPhone()
                // Acknowledge only when the user can see the request: a posted notification or the app on screen
                // (its pending SOS dialog). Otherwise the watch times out and tells the user to call 115 directly.
                // The acknowledgement means receipt by Esmarch, never dispatch of an ambulance.
                if (shown || AppVisibility.visible) Wearable.getMessageClient(this).sendMessage(event.sourceNodeId, WearBridge.ACK_PATH, event.data)
            }
            WearBridge.ACK_PATH -> if (id == preferences.getString("sos_request", null)) {
                preferences.edit().putString("sos_ack", id).apply()
            }
        }
    }

    /** Posts the SOS notification; returns false when it cannot be shown (no permission or launcher intent). */
    private fun notifyPhone(): Boolean {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("watch_sos", "Yêu cầu từ đồng hồ", NotificationManager.IMPORTANCE_HIGH))
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        val intent = packageManager.getLaunchIntentForPackage(packageName)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP) ?: return false
        val pending = PendingIntent.getActivity(this, 115, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = android.app.Notification.Builder(this, "watch_sos")
            .setSmallIcon(android.R.drawable.ic_dialog_alert).setContentTitle("Esmarch · SOS từ đồng hồ")
            .setContentText("Mở để gọi 115. Chưa có cuộc gọi hay điều phối cấp cứu.")
            .setContentIntent(pending).setAutoCancel(true).build()
        manager.notify(115, notification)
        return manager.areNotificationsEnabled()
    }
}

/** Whether the phone app is on screen; set by the activity so watch SOS requests can be acknowledged. */
object AppVisibility {
    @Volatile var visible = false
}
