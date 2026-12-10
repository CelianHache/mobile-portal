package ca.uqac.mobile.dioramaportal.Call

import org.json.JSONObject
import org.webrtc.IceCandidate
import org.webrtc.SessionDescription

/**
 * Messages de signalisation WebRTC, échangés en JSON (une ligne) par le socket TCP de PeerLink :
 * - `{"type":"offer","sdp":…}` / `{"type":"answer","sdp":…}` : description de la session ;
 * - `{"type":"ice","sdpMid":…,"sdpMLineIndex":…,"candidate":…}` : une adresse où nous joindre.
 */
internal object Signaling {

    sealed interface Message
    data class Offer(val sdp: SessionDescription) : Message
    data class Answer(val sdp: SessionDescription) : Message
    data class Ice(val candidate: IceCandidate) : Message

    fun offer(sdp: SessionDescription): String =
        JSONObject().put("type", "offer").put("sdp", sdp.description).toString()

    fun answer(sdp: SessionDescription): String =
        JSONObject().put("type", "answer").put("sdp", sdp.description).toString()

    fun ice(c: IceCandidate): String =
        JSONObject()
            .put("type", "ice")
            .put("sdpMid", c.sdpMid)
            .put("sdpMLineIndex", c.sdpMLineIndex)
            .put("candidate", c.sdp)
            .toString()

    /** Message reçu, ou null s'il est illisible ou d'un type inconnu. */
    fun parse(json: String): Message? = runCatching {
        val msg = JSONObject(json)
        when (msg.optString("type")) {
            "offer" -> Offer(SessionDescription(SessionDescription.Type.OFFER, msg.getString("sdp")))
            "answer" -> Answer(SessionDescription(SessionDescription.Type.ANSWER, msg.getString("sdp")))
            "ice" -> Ice(IceCandidate(msg.getString("sdpMid"), msg.getInt("sdpMLineIndex"), msg.getString("candidate")))
            else -> null
        }
    }.getOrNull()

    /** « candidate:… 1 udp 2122260223 10.23.241.53 45678 typ host … » → « udp 10.23.241.53:45678 host ». */
    fun describe(c: IceCandidate): String {
        val f = c.sdp.split(' ')
        return if (f.size >= 8) "${f[2]} ${f[4]}:${f[5]} ${f[7]}" else c.sdp
    }
}
