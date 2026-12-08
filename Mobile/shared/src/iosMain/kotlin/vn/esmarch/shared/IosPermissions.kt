@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package vn.esmarch.shared

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionRecordPermissionGranted
import platform.Speech.SFSpeechRecognizer
import platform.Speech.SFSpeechRecognizerAuthorizationStatus
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNUserNotificationCenter

/**
 * Runtime permissions on iOS. [AppPermission.MICROPHONE] means "can listen": the microphone and speech recognition
 * (SFSpeechRecognizer) are both required. Results are always delivered on the main thread.
 */
internal class PermissionService(private val location: LocationService) {
    /** Cached because the notification settings can only be read asynchronously. */
    private var notificationsAllowed = false

    init { refreshNotifications() }

    fun granted(permission: AppPermission): Boolean = when (permission) {
        AppPermission.LOCATION -> location.authorized
        AppPermission.MICROPHONE -> microphoneGranted() && speechGranted()
        AppPermission.NOTIFICATIONS -> notificationsAllowed
    }

    fun request(permission: AppPermission, onResult: (Boolean) -> Unit) {
        when (permission) {
            AppPermission.LOCATION -> location.requestAuthorization(onResult)
            AppPermission.MICROPHONE -> requestListening(onResult)
            AppPermission.NOTIFICATIONS -> requestNotifications(onResult)
        }
    }

    private fun microphoneGranted(): Boolean = AVAudioSession.sharedInstance().recordPermission == AVAudioSessionRecordPermissionGranted

    private fun speechGranted(): Boolean =
        SFSpeechRecognizer.authorizationStatus() == SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusAuthorized

    /** Asks for the microphone, then for speech recognition; answered at once when the user already decided. */
    private fun requestListening(onResult: (Boolean) -> Unit) {
        AVAudioSession.sharedInstance().requestRecordPermission { microphone ->
            if (!microphone) {
                onMain { onResult(false) }
            } else {
                SFSpeechRecognizer.requestAuthorization { status ->
                    val allowed = status == SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusAuthorized
                    onMain { onResult(allowed) }
                }
            }
        }
    }

    private fun requestNotifications(onResult: (Boolean) -> Unit) {
        val options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
        UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(options) { granted, _ ->
            onMain { notificationsAllowed = granted; onResult(granted) }
        }
    }

    private fun refreshNotifications() {
        UNUserNotificationCenter.currentNotificationCenter().getNotificationSettingsWithCompletionHandler { settings ->
            val status = settings?.authorizationStatus
            val allowed = status == UNAuthorizationStatusAuthorized || status == UNAuthorizationStatusProvisional ||
                status == UNAuthorizationStatusEphemeral
            onMain { notificationsAllowed = allowed }
        }
    }
}
