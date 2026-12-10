package ca.uqac.mobile.dioramaportal.Connection

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.net.Socket

/** Demande d'appel entrante, affichée à l'utilisateur : adresse et nom de l'appareil. */
data class IncomingRequest(val from: String, val name: String)

/**
 * La demande entrante en attente de réponse (la pop-up « Accepter / Refuser ») : son socket
 * est mis de côté jusqu'à ce que l'utilisateur réponde, ou que le délai expire.
 *
 * Pas de verrou à soi : [PeerLink] appelle tout sous son propre verrou, pour vérifier
 * « déjà en appel ou demande déjà affichée » d'un seul coup.
 */
internal class PendingRequest(private val scope: CoroutineScope) {

    private val _request = MutableStateFlow<IncomingRequest?>(null)
    /** Ce que la pop-up affiche (null = pas de pop-up). */
    val request: StateFlow<IncomingRequest?> = _request.asStateFlow()

    private var socket: Socket? = null
    private var reader: BufferedReader? = null
    private var timeout: Job? = null

    val isPending: Boolean get() = socket != null

    /** Ce socket est-il celui de la demande affichée ? */
    fun holds(s: Socket): Boolean = socket === s

    /** Met la demande de côté et affiche la pop-up. Sans réponse après [timeoutMs] : [onTimeout]. */
    fun hold(s: Socket, r: BufferedReader, request: IncomingRequest, timeoutMs: Long, onTimeout: () -> Unit) {
        socket = s
        reader = r
        _request.value = request
        timeout = scope.launch { delay(timeoutMs); onTimeout() }
    }

    /** Retire la demande (ferme la pop-up) et rend son socket, ou null s'il n'y en avait pas. */
    fun take(): Pair<Socket, BufferedReader>? {
        val s = socket ?: return null
        val r = reader!!
        socket = null
        reader = null
        timeout?.cancel()
        timeout = null
        _request.value = null
        return s to r
    }
}
