package ca.uqac.mobile.dioramaportal.Call

import android.content.Context
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.EglBase
import org.webrtc.PeerConnectionFactory
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSink
import org.webrtc.VideoSource
import org.webrtc.VideoTrack

/**
 * Caméra frontale → piste vidéo WebRTC ([track]), envoyée à l'autre et affichée chez nous
 * par les relais [sinks].
 *
 * Pas de thread à soi : toutes les méthodes sont appelées depuis le thread de [VideoCall].
 */
internal class CameraCapture(
    context: Context,
    private val factory: PeerConnectionFactory,
    private val eglBase: EglBase,
    private val log: (String) -> Unit,
    private val sinks: List<VideoSink>,
) {
    private val appContext = context.applicationContext
    private var capturer: CameraVideoCapturer? = null
    private var textureHelper: SurfaceTextureHelper? = null
    private var source: VideoSource? = null

    /** Piste à donner à la connexion (null tant que la caméra n'est pas ouverte). */
    var track: VideoTrack? = null
        private set

    val isOpen: Boolean get() = capturer != null

    // App en arrière-plan : la caméra ne doit pas tourner (Android la bloque de toute façon).
    private var paused = false

    fun open() {
        if (isOpen) return
        try {
            val enumerator = Camera2Enumerator(appContext)
            val name = enumerator.deviceNames.firstOrNull { enumerator.isFrontFacing(it) }
                ?: enumerator.deviceNames.first()
            val helper = SurfaceTextureHelper.create("CaptureThread", eglBase.eglBaseContext)
            val src = factory.createVideoSource(false)
            val cam = enumerator.createCapturer(name, null)
            cam.initialize(helper, appContext, src.capturerObserver)
            // 4:3 pour garder le cercle fisheye. Si l'appel arrive app en arrière-plan,
            // la capture démarrera au retour sur l'app (resume).
            if (!paused) cam.startCapture(WIDTH, HEIGHT, FPS)
            val t = factory.createVideoTrack("camera", src)
            t.setEnabled(!paused)
            sinks.forEach { t.addSink(it) }
            textureHelper = helper
            source = src
            capturer = cam
            track = t
        } catch (e: Exception) {
            log("Caméra indisponible : ${e.message}")
        }
    }

    fun close() {
        runCatching { capturer?.stopCapture() }
        capturer?.dispose()
        capturer = null
        track?.dispose()
        track = null
        source?.dispose()
        source = null
        textureHelper?.dispose()
        textureHelper = null
    }

    /** App en arrière-plan : la caméra s'arrête, plus aucune image n'est envoyée. */
    fun pause() {
        paused = true
        runCatching { capturer?.stopCapture() }
        track?.setEnabled(false)
    }

    /** App au premier plan : la caméra repart. */
    fun resume() {
        if (!paused) return
        paused = false
        track?.setEnabled(true)
        capturer?.startCapture(WIDTH, HEIGHT, FPS)
    }

    private companion object {
        const val WIDTH = 960
        const val HEIGHT = 720
        const val FPS = 30
    }
}
