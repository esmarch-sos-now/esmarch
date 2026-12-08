package vn.esmarch.platform

import android.content.Context
import android.content.pm.PackageManager
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await
import vn.esmarch.core.Session
import java.util.UUID

class WearBridge(private val context: Context) {
    private suspend fun peers() = Wearable.getCapabilityClient(context)
        .getCapability(if (isWatch(context)) "esmarch_phone" else "esmarch_watch", CapabilityClient.FILTER_REACHABLE).await().nodes
    suspend fun connectedDevices(): List<String> = peers().map { it.displayName }
    suspend fun publish(session: Session) {
        val request = PutDataMapRequest.create(SESSION_PATH).apply { dataMap.putString("session", SessionStore.encode(session)) }
        Wearable.getDataClient(context).putDataItem(request.asPutDataRequest().setUrgent()).await()
    }
    suspend fun requestSos(): String {
        val nodes = peers()
        check(nodes.isNotEmpty()) { "Chưa kết nối điện thoại. Hãy mở ứng dụng Esmarch trên điện thoại." }
        val requestId = UUID.randomUUID().toString()
        SessionStore(context).preferences.edit().putString("sos_request", requestId).putLong("sos_request_at", System.currentTimeMillis()).remove("sos_ack").apply()
        nodes.forEach { Wearable.getMessageClient(context).sendMessage(it.id, SOS_PATH, requestId.toByteArray(Charsets.UTF_8)).await() }
        return requestId
    }
    companion object {
        const val SESSION_PATH = "/esmarch/session"
        const val SOS_PATH = "/esmarch/sos"
        const val ACK_PATH = "/esmarch/sos-ack"
        fun isWatch(context: Context) = context.packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)
    }
}
