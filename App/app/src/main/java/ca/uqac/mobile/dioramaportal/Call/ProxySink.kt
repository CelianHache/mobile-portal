package ca.uqac.mobile.dioramaportal.Call

import org.webrtc.VideoFrame
import org.webrtc.VideoSink

/**
 * Relais vers une vue qui peut apparaître ou disparaître avec l'écran.
 *
 * La piste WebRTC est branchée une seule fois sur ce relais, pour tout l'appel ; les vues
 * (recréées à chaque rotation) se branchent et se débranchent en changeant [target].
 *
 * [transform] reçoit l'image et [viewportRatio], et peut remplacer l'image (null = image
 * d'origine) ; la nouvelle est libérée ici.
 */
class ProxySink(private val transform: ((VideoFrame, Float) -> VideoFrame?)? = null) : VideoSink {
    @Volatile var target: VideoSink? = null

    /** Format largeur/hauteur de la zone où la vue peut s'afficher, donné par l'écran (0 = inconnu). */
    @Volatile var viewportRatio = 0f

    /** Ratio largeur/hauteur affiché de la dernière image reçue, avant [transform] (0 = aucune). */
    @Volatile var sourceRatio = 0f
        private set

    override fun onFrame(frame: VideoFrame) {
        sourceRatio = frame.rotatedWidth.toFloat() / frame.rotatedHeight
        val t = target ?: return
        val out = transform?.invoke(frame, viewportRatio)
        if (out == null) {
            t.onFrame(frame)
        } else {
            t.onFrame(out)
            out.release()
        }
    }
}
