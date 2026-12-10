package ca.uqac.mobile.dioramaportal.Call

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.MediaConstraints
import org.webrtc.PeerConnectionFactory

/**
 * Son de l'appel : la piste micro envoyée à l'autre, et le routage vers le haut-parleur.
 * Le son reçu, lui, est joué tout seul par le module audio de la fabrique WebRTC.
 *
 * Pas de thread à soi : toutes les méthodes sont appelées depuis le thread de [VideoCall].
 */
internal class CallAudio(
    context: Context,
    private val factory: PeerConnectionFactory,
    private val log: (String) -> Unit,
) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private var source: AudioSource? = null
    private var track: AudioTrack? = null
    private var savedAudioMode = AudioManager.MODE_NORMAL

    /** App en arrière-plan : micro coupé quoi qu'il arrive. */
    private var paused = false

    private val _muted = MutableStateFlow(true)
    /** Micro coupé : c'est le cas au début de chaque appel, jusqu'au bouton « Activer le micro ». */
    val muted: StateFlow<Boolean> = _muted

    /** Crée la piste micro (une seule fois) et passe le son sur le haut-parleur. */
    fun start(): AudioTrack {
        track?.let { return it }
        val s = factory.createAudioSource(MediaConstraints())
        val t = factory.createAudioTrack("micro", s)
        source = s
        track = t
        applyEnabled()
        routeToSpeaker(true)
        return t
    }

    fun stop() {
        track?.dispose()
        track = null
        source?.dispose()
        source = null
        routeToSpeaker(false)
        _muted.value = true // l'appel suivant recommence micro coupé
    }

    /** Coupe ou réactive notre micro : l'autre appareil ne reçoit plus que du silence. */
    fun setMuted(muted: Boolean) {
        _muted.value = muted
        applyEnabled()
        log(if (muted) "Micro coupé" else "Micro réactivé")
    }

    /** App en arrière-plan ([paused] = true) ou de retour à l'écran. */
    fun setPaused(paused: Boolean) {
        this.paused = paused
        applyEnabled()
    }

    private fun applyEnabled() {
        track?.setEnabled(!_muted.value && !paused)
    }

    /**
     * Mode « communication » (celui des appels : annulation d'écho active) et son sur le
     * haut-parleur plutôt que l'écouteur : le téléphone est posé dans le diorama, pas à l'oreille.
     */
    private fun routeToSpeaker(on: Boolean) {
        val am = audioManager ?: return
        runCatching {
            if (on) {
                savedAudioMode = am.mode
                am.mode = AudioManager.MODE_IN_COMMUNICATION
                if (Build.VERSION.SDK_INT >= 31) {
                    am.availableCommunicationDevices
                        .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                        ?.let { am.setCommunicationDevice(it) }
                } else {
                    @Suppress("DEPRECATION")
                    am.isSpeakerphoneOn = true
                }
            } else {
                if (Build.VERSION.SDK_INT >= 31) {
                    am.clearCommunicationDevice()
                } else {
                    @Suppress("DEPRECATION")
                    am.isSpeakerphoneOn = false
                }
                am.mode = savedAudioMode
            }
        }.onFailure { log("Son : routage impossible : ${it.message}") }
    }
}
