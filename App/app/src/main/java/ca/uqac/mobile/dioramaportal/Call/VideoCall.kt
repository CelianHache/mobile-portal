package ca.uqac.mobile.dioramaportal.Call

import android.content.Context
import android.os.Handler
import android.os.Looper
import ca.uqac.mobile.dioramaportal.PortalShape
import kotlinx.coroutines.flow.StateFlow
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.Logging
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.VideoTrack
import org.webrtc.audio.JavaAudioDeviceModule
import java.util.concurrent.Executors

/**
 * Appel vidéo WebRTC minimal entre deux pairs, sans serveur :
 * - pas de STUN/TURN, seulement les candidats « hôte » (Wi-Fi, point d'accès, Tailscale) ;
 * - la signalisation (offre, réponse, candidats ICE, voir [Signaling]) passe par [sendSignal],
 *   c'est-à-dire par le socket TCP de [ca.uqac.mobile.dioramaportal.Connection.PeerLink].
 *
 * Chef d'orchestre : la caméra est dans [CameraCapture], le micro dans [CallAudio], et
 * l'affichage passe par des [ProxySink]. Ici : la connexion WebRTC elle-même.
 *
 * Toutes les opérations passent par un seul thread ([executor]) pour éviter les courses,
 * y compris celles de [camera] et [audio].
 */
class VideoCall(
    context: Context,
    private val sendSignal: (String) -> Unit,
    private val log: (String) -> Unit,
) {
    private val appContext = context.applicationContext
    val eglBase: EglBase = EglBase.create()
    private val executor = Executors.newSingleThreadExecutor()

    /** Recadrage / étirement appliqué à la vidéo reçue (lu sur le thread de décodage). */
    @Volatile var portalShape = PortalShape()

    // Les vues s'y branchent quand elles existent (voir l'écran Compose).
    val localSink = ProxySink()
    val remoteSink = ProxySink { frame, viewport -> portalShape.transform(frame, viewport) }

    /** Test sans appel : notre caméra, avec la même forme de portail que la vidéo reçue. */
    val previewSink = ProxySink { frame, viewport -> portalShape.transform(frame, viewport) }

    // Le module audio Java de WebRTC enregistre le micro et joue le son reçu.
    private val audioDevice: JavaAudioDeviceModule
    private val factory: PeerConnectionFactory
    private val camera: CameraCapture
    private val audio: CallAudio
    private var pc: PeerConnection? = null

    /** Micro coupé : c'est le cas au début de chaque appel, jusqu'au bouton « Activer le micro ». */
    val micMuted: StateFlow<Boolean> get() = audio.muted

    /** Appelé dès que la liaison vidéo est coupée (réseau coupé, autre appareil disparu). */
    var onConnectionLost: (() -> Unit)? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val lostRunnable = Runnable {
        log("WebRTC : connexion perdue, on raccroche")
        onConnectionLost?.invoke()
    }

    // Test caméra en cours (sans appel) : la caméra tourne même si pc == null.
    private var previewing = false

    // Les candidats ICE qui arrivent avant la description distante sont mis de côté.
    private var remoteDescriptionSet = false
    private val pendingCandidates = mutableListOf<IceCandidate>()

    init {
        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(appContext)
                .createInitializationOptions()
        )
        // Erreurs natives de WebRTC visibles dans logcat (tag org.webrtc.Logging).
        Logging.enableLogToDebugOutput(Logging.Severity.LS_WARNING)
        // Annulation d'écho et réduction de bruit matérielles quand le téléphone en a :
        // indispensable en haut-parleur, sinon l'autre s'entend en écho.
        audioDevice = JavaAudioDeviceModule.builder(appContext)
            .setUseHardwareAcousticEchoCanceler(true)
            .setUseHardwareNoiseSuppressor(true)
            .createAudioDeviceModule()
        factory = PeerConnectionFactory.builder()
            .setAudioDeviceModule(audioDevice)
            // Le NetworkMonitor Android ne voit ni le point d'accès (swlan0) ni certains VPN,
            // et WebRTC se retrouvait sans aucune interface (« Machine has no networks »).
            // Sans lui, WebRTC liste directement toutes les interfaces du système.
            .setOptions(PeerConnectionFactory.Options().apply { disableNetworkMonitor = true })
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBase.eglBaseContext))
            .createPeerConnectionFactory()
        camera = CameraCapture(appContext, factory, eglBase, log, sinks = listOf(localSink, previewSink))
        audio = CallAudio(appContext, factory, log)
    }

    /** Démarre la caméra et la connexion. L'initiateur envoie l'offre. */
    fun start(initiator: Boolean) = executor.execute {
        if (pc != null) return@execute
        camera.open() // déjà ouverte si un test caméra était en cours

        val config = PeerConnection.RTCConfiguration(emptyList()).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
        }
        val peer = factory.createPeerConnection(config, observer) ?: run {
            log("WebRTC : impossible de créer la connexion")
            return@execute
        }
        pc = peer
        camera.track?.let { peer.addTrack(it, listOf(STREAM_ID)) }
        peer.addTrack(audio.start(), listOf(STREAM_ID))

        if (initiator) {
            peer.createOffer(object : SdpAdapter("createOffer") {
                override fun onCreateSuccess(sdp: SessionDescription) {
                    peer.setLocalDescription(SdpAdapter("setLocal(offer)"), sdp)
                    sendSignal(Signaling.offer(sdp))
                    log("WebRTC : offre envoyée")
                }
            }, MediaConstraints())
        }
    }

    /** Traite un message de signalisation reçu de l'autre appareil. */
    fun handleSignal(json: String) = executor.execute {
        val peer = pc ?: return@execute
        when (val msg = Signaling.parse(json)) {
            is Signaling.Offer -> {
                log("WebRTC : offre reçue")
                peer.setRemoteDescription(object : SdpAdapter("setRemote(offer)") {
                    override fun onSetSuccess() {
                        onRemoteDescriptionSet()
                        peer.createAnswer(object : SdpAdapter("createAnswer") {
                            override fun onCreateSuccess(sdp: SessionDescription) {
                                peer.setLocalDescription(SdpAdapter("setLocal(answer)"), sdp)
                                sendSignal(Signaling.answer(sdp))
                                log("WebRTC : réponse envoyée")
                            }
                        }, MediaConstraints())
                    }
                }, msg.sdp)
            }
            is Signaling.Answer -> {
                log("WebRTC : réponse reçue")
                peer.setRemoteDescription(object : SdpAdapter("setRemote(answer)") {
                    override fun onSetSuccess() = onRemoteDescriptionSet()
                }, msg.sdp)
            }
            is Signaling.Ice -> {
                log("ICE distant : ${Signaling.describe(msg.candidate)}")
                if (remoteDescriptionSet) peer.addIceCandidate(msg.candidate)
                else pendingCandidates += msg.candidate
            }
            null -> Unit
        }
    }

    /** App en arrière-plan : la caméra s'arrête, plus aucune image n'est envoyée, micro coupé. */
    fun pauseCamera() = executor.execute {
        camera.pause()
        audio.setPaused(true)
    }

    /** App au premier plan : la caméra repart, le micro aussi s'il n'était pas coupé. */
    fun resumeCamera() = executor.execute {
        camera.resume()
        audio.setPaused(false)
    }

    /** Coupe ou réactive notre micro : l'autre appareil ne reçoit plus que du silence. */
    fun setMicMuted(muted: Boolean) = executor.execute { audio.setMuted(muted) }

    /** Test caméra sans appel : démarre la caméra seule (aucune connexion). */
    fun startPreview() = executor.execute {
        previewing = true
        camera.open()
    }

    /** Fin du test caméra : coupe la caméra, sauf si un appel l'utilise. */
    fun stopPreview() = executor.execute {
        previewing = false
        if (pc == null) camera.close()
    }

    /** Raccroche : ferme la connexion et coupe la caméra (sauf test caméra en cours). */
    fun stop() = executor.execute {
        mainHandler.removeCallbacks(lostRunnable)
        pc?.dispose()
        pc = null
        remoteDescriptionSet = false
        pendingCandidates.clear()
        audio.stop()
        if (!previewing) camera.close()
    }

    fun release() {
        stop()
        executor.execute {
            previewing = false
            camera.close()
            factory.dispose()
            audioDevice.release()
            eglBase.release()
        }
        executor.shutdown()
    }

    private fun onRemoteDescriptionSet() = executor.execute {
        remoteDescriptionSet = true
        pendingCandidates.forEach { pc?.addIceCandidate(it) }
        pendingCandidates.clear()
    }

    private val observer = object : PeerConnection.Observer {

        override fun onIceCandidate(candidate: IceCandidate) {
            log("ICE local : ${Signaling.describe(candidate)}")
            sendSignal(Signaling.ice(candidate))
        }

        override fun onTrack(transceiver: RtpTransceiver) {
            when (val track = transceiver.receiver.track()) {
                is VideoTrack -> track.addSink(remoteSink)
                // Le son reçu est joué tout seul par le module audio : rien à brancher.
                is AudioTrack -> log("WebRTC : son de l'autre appareil reçu")
            }
        }

        override fun onIceConnectionChange(state: PeerConnection.IceConnectionState) {
            log("WebRTC : ICE $state")
            when (state) {
                // Liaison coupée (plus de nouvelles de l'autre) ou perdue : on raccroche tout de
                // suite, sans attendre qu'elle revienne. removeCallbacks évite de raccrocher deux
                // fois quand DISCONNECTED est suivi de FAILED.
                PeerConnection.IceConnectionState.DISCONNECTED,
                PeerConnection.IceConnectionState.FAILED -> {
                    mainHandler.removeCallbacks(lostRunnable)
                    mainHandler.post(lostRunnable)
                }
                else -> Unit
            }
        }

        override fun onSignalingChange(state: PeerConnection.SignalingState) {}
        override fun onIceConnectionReceivingChange(receiving: Boolean) {}
        override fun onIceGatheringChange(state: PeerConnection.IceGatheringState) {
            if (state == PeerConnection.IceGatheringState.COMPLETE) log("WebRTC : collecte des adresses terminée")
        }
        override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>) {}
        override fun onAddStream(stream: MediaStream) {}
        override fun onRemoveStream(stream: MediaStream) {}
        override fun onDataChannel(channel: DataChannel) {}
        override fun onRenegotiationNeeded() {}
    }

    /** SdpObserver qui journalise les erreurs ; on ne surcharge que ce qui sert. */
    private open inner class SdpAdapter(private val what: String) : SdpObserver {
        override fun onCreateSuccess(sdp: SessionDescription) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) = log("WebRTC : échec $what : $error")
        override fun onSetFailure(error: String?) = log("WebRTC : échec $what : $error")
    }

    private companion object {
        /** Regroupe vidéo et son : le receveur les synchronise. */
        const val STREAM_ID = "diorama"
    }
}
