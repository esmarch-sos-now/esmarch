@file:OptIn(ExperimentalForeignApi::class, ExperimentalResourceApi::class, BetaInteropApi::class)

package vn.esmarch.shared

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap
import platform.AVFAudio.AVAudioPlayer
import platform.AudioToolbox.AudioServicesPlaySystemSound
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSItemProvider
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import platform.Foundation.dataWithBytes
import platform.Foundation.writeToFile
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIColor
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UIRectFill
import platform.darwin.NSObject
import platform.posix.memcpy
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// ---- CPR metronome ----

/**
 * Beat of the CPR metronome on iOS: a 60 ms 1 kHz tone (AVAudioPlayer, plays with the silent switch on like the
 * Android music-stream tone; a system click when the player cannot be created) and a rigid haptic tap.
 */
internal class IosBeatFeedback : BeatFeedback {
    private var sound = false
    private var player: AVAudioPlayer? = null
    private var haptics: UIImpactFeedbackGenerator? = null

    override fun prepare(sound: Boolean, haptics: Boolean) {
        release()
        this.sound = sound
        if (sound) {
            AudioSessions.preparePlayback()
            player = AVAudioPlayer(data = tickWave().toNSData(), error = null).also { it.volume = 0.8f; it.prepareToPlay() }
        }
        if (haptics) {
            this.haptics = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleRigid).also { it.prepare() }
        }
    }

    override fun beat() {
        if (sound) {
            val player = player
            if (player != null) { player.currentTime = 0.0; player.play() } else AudioServicesPlaySystemSound(1104u)
        }
        haptics?.let { it.impactOccurred(); it.prepare() }
    }

    override fun release() {
        player?.stop()
        player = null
        haptics = null
        sound = false
    }
}

/** A mono 16-bit 44.1 kHz WAV: 60 ms of a 1 kHz sine with 5 ms fades (no clicks). */
private fun tickWave(): ByteArray {
    val rate = 44_100
    val samples = rate * 60 / 1000
    val fade = rate * 5 / 1000
    val dataBytes = samples * 2
    val out = ByteArray(44 + dataBytes)
    var at = 0
    fun text(value: String) { value.forEach { out[at++] = it.code.toByte() } }
    fun int32(value: Int) { repeat(4) { out[at++] = (value shr (8 * it)).toByte() } }
    fun int16(value: Int) { repeat(2) { out[at++] = (value shr (8 * it)).toByte() } }
    text("RIFF"); int32(36 + dataBytes); text("WAVE")
    text("fmt "); int32(16); int16(1); int16(1); int32(rate); int32(rate * 2); int16(2); int16(16)
    text("data"); int32(dataBytes)
    for (i in 0 until samples) {
        val envelope = min(1.0, min(i, samples - 1 - i).toDouble() / fade)
        int16((sin(2 * PI * 1_000 * i / rate) * envelope * 0.7 * Short.MAX_VALUE).roundToInt())
    }
    return out
}

// ---- Photos ----

/** Presents the system photo picker (PHPicker, images only); picked photos are copied to JPEG files in tmp/. */
internal class PhotoPickerLauncher(private val maxItems: Int, private val onPicked: (List<String>) -> Unit) {
    private val scope = MainScope()
    // PHPickerViewController holds its delegate weakly
    private val delegate = PhotoPickerDelegate { providers ->
        scope.launch {
            val paths = providers.mapNotNull { PhotoFiles.store(it) }
            if (paths.isNotEmpty()) onPicked(paths)
        }
    }

    fun launch() {
        val presenter = topViewController() ?: return
        val configuration = PHPickerConfiguration()
        configuration.filter = PHPickerFilter.imagesFilter
        configuration.selectionLimit = maxItems.coerceAtLeast(1).toLong()
        val picker = PHPickerViewController(configuration = configuration)
        picker.delegate = delegate
        presenter.presentViewController(picker, animated = true, completion = null)
    }

    fun dispose() = scope.cancel()
}

private class PhotoPickerDelegate(private val onProviders: (List<NSItemProvider>) -> Unit) : NSObject(),
    PHPickerViewControllerDelegateProtocol {
    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val providers = didFinishPicking.mapNotNull { (it as? PHPickerResult)?.itemProvider }
        if (providers.isNotEmpty()) onProviders(providers)
    }
}

/** Picked photos as JPEG files; the file path is the photo reference of [AppPlatform.rememberPhotoPicker]. */
internal object PhotoFiles {
    private const val IMAGE_TYPE = "public.image"
    /** Stored copies keep enough detail for [jpeg] (1280 px by default) and for zooming thumbnails. */
    private const val STORE_MAX_SIDE = 2560

    /** Copies the picked image to tmp/esmarch-photos as an upright JPEG; null when it cannot be read. */
    suspend fun store(provider: NSItemProvider): String? {
        if (!provider.hasItemConformingToTypeIdentifier(IMAGE_TYPE)) return null
        val data = suspendCancellableCoroutine<NSData?> { continuation ->
            provider.loadDataRepresentationForTypeIdentifier(IMAGE_TYPE) { data, _ ->
                if (continuation.isActive) continuation.resume(data)
            }
        } ?: return null
        return withContext(Dispatchers.Default) {
            val image = UIImage.imageWithData(data) ?: return@withContext null
            val jpeg = UIImageJPEGRepresentation(image.rendered(STORE_MAX_SIDE), 0.9) ?: return@withContext null
            val folder = NSTemporaryDirectory().trimEnd('/') + "/esmarch-photos"
            NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
            val path = "$folder/${NSUUID().UUIDString}.jpg"
            if (jpeg.writeToFile(path, atomically = true)) path else null
        }
    }

    suspend fun thumbnail(photo: String, minSide: Int): ImageBitmap? = withContext(Dispatchers.Default) {
        runCatching {
            val image = UIImage.imageWithContentsOfFile(photo) ?: return@runCatching null
            val jpeg = UIImageJPEGRepresentation(image.rendered(max(minSide, 1)), 0.9) ?: return@runCatching null
            jpeg.toByteArray().decodeToImageBitmap()
        }.getOrNull()
    }

    suspend fun jpeg(photo: String, maxSide: Int): ByteArray? = withContext(Dispatchers.Default) {
        val image = UIImage.imageWithContentsOfFile(photo) ?: return@withContext null
        UIImageJPEGRepresentation(image.rendered(max(maxSide, 1)), 0.8)?.toByteArray()
    }
}

/**
 * The image drawn upright (EXIF orientation applied) on white at 1x, its longest side at most [maxSide] px.
 * Thread-safe (UIGraphicsImageRenderer), so it runs off the main thread.
 */
private fun UIImage.rendered(maxSide: Int): UIImage {
    val (pointWidth, pointHeight) = size.useContents { width to height }
    val width = pointWidth * scale
    val height = pointHeight * scale
    if (width <= 0.0 || height <= 0.0) return this
    val factor = min(1.0, maxSide / max(width, height))
    val targetWidth = max(1.0, (width * factor).roundToInt().toDouble())
    val targetHeight = max(1.0, (height * factor).roundToInt().toDouble())
    val format = UIGraphicsImageRendererFormat()
    format.scale = 1.0
    format.opaque = true
    val renderer = UIGraphicsImageRenderer(size = CGSizeMake(targetWidth, targetHeight), format = format)
    return renderer.imageWithActions { _ ->
        val bounds = CGRectMake(0.0, 0.0, targetWidth, targetHeight)
        UIColor.whiteColor.setFill()
        UIRectFill(bounds)
        drawInRect(bounds)
    }
}

// ---- NSData ----

internal fun ByteArray.toNSData(): NSData = usePinned { pinned ->
    NSData.dataWithBytes(if (isEmpty()) null else pinned.addressOf(0), size.toULong())
}

internal fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    val out = ByteArray(size)
    if (size > 0) out.usePinned { pinned -> memcpy(pinned.addressOf(0), bytes, length) }
    return out
}
