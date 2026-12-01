package ca.uqac.mobile.dioramaportal

import org.webrtc.VideoFrame
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Forme du portail : comment l'image reçue est recadrée puis étirée avant l'affichage.
 * Utile avec une lentille fisheye 180° : l'image utile n'est qu'un cercle au centre,
 * on zoome dessus puis on l'étire pour remplir l'écran comme une vraie fenêtre.
 *
 * Tout est exprimé dans le sens d'affichage (rotation de l'image déjà appliquée) :
 * - [zoom] ≥ 1 : agrandit l'image sans la déformer (comme sur YouTube). Elle occupe d'abord les
 *   bandes noires autour d'elle ; seul ce qui dépasse de la zone d'affichage est rogné ;
 * - [stretch] : étirement horizontal (> 1 plus large, < 1 plus haut) ;
 * - [offsetX], [offsetY] : décalage du recadrage dans la marge laissée par le zoom,
 *   de -1 (tout à gauche / en haut) à +1 (tout à droite / en bas). Sur un axe où l'image est
 *   encore visible en entier, il n'y a pas de marge : le décalage n'a aucun effet.
 */
data class PortalShape(
    val zoom: Float = 1f,
    val stretch: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
) {
    val isIdentity get() = zoom == 1f && stretch == 1f && offsetX == 0f && offsetY == 0f

    /**
     * Part visible de l'image (largeur, hauteur, de 0 à 1) une fois agrandie de [zoom].
     * [imageRatio] : format de l'image, étirement compris ; [viewportRatio] : format de la zone
     * d'affichage (0 = inconnu : on rogne autant sur les deux axes).
     */
    fun visibleFractions(imageRatio: Float, viewportRatio: Float): Pair<Float, Float> {
        if (viewportRatio <= 0f) return 1f / zoom to 1f / zoom
        // Sans zoom, l'image touche deux bords ; sur l'autre axe, elle a cette place pour grandir.
        val room = imageRatio / viewportRatio
        return if (room >= 1f) 1f / zoom to min(1f, room / zoom)
        else min(1f, 1f / (room * zoom)) to 1f / zoom
    }

    /**
     * Forme après un glissement de [dx], [dy] pixels dans une zone de [viewW] × [viewH] : l'image
     * suit le doigt. Aucun effet sur un axe où elle ne dépasse pas de la zone.
     */
    fun panned(dx: Float, dy: Float, imageRatio: Float, viewW: Float, viewH: Float): PortalShape {
        // Ce qui dépasse de la zone, en pixels : le décalage (-1 à +1) parcourt exactement cette marge.
        val marginX = min(viewW, viewH * imageRatio) * zoom - viewW
        val marginY = min(viewH, viewW / imageRatio) * zoom - viewH
        // L'image va à droite quand la partie visible va à gauche, d'où le signe moins.
        fun shift(offset: Float, d: Float, margin: Float) =
            if (margin < 1f) offset else (offset - 2f * d / margin).coerceIn(-MAX_OFFSET, MAX_OFFSET)
        return copy(offsetX = shift(offsetX, dx, marginX), offsetY = shift(offsetY, dy, marginY))
    }

    /**
     * Nouvelle image recadrée et étirée (à libérer par l'appelant), ou null si rien à faire.
     * [viewportRatio] : format de la zone d'affichage, voir [visibleFractions].
     * Pour une image GPU (cas du décodeur matériel), c'est seulement une matrice : pas de copie.
     */
    fun transform(frame: VideoFrame, viewportRatio: Float): VideoFrame? {
        if (isIdentity) return null
        val buf = frame.buffer
        val bw = buf.width
        val bh = buf.height
        val rot = ((frame.rotation % 360) + 360) % 360
        val swap = rot % 180 != 0

        // Part visible dans le sens d'affichage, puis ramenée au sens de l'image (avant rotation).
        val imageRatio = frame.rotatedWidth.toFloat() / frame.rotatedHeight * stretch
        val (fx, fy) = visibleFractions(imageRatio, viewportRatio)
        val cw = even((bw * if (swap) fy else fx).roundToInt()).coerceIn(2, bw)
        val ch = even((bh * if (swap) fx else fy).roundToInt()).coerceIn(2, bh)

        // Décalage du sens d'affichage vers le sens de l'image (avant rotation).
        val (ox, oy) = when (rot) {
            90 -> offsetY to -offsetX
            180 -> -offsetX to -offsetY
            270 -> -offsetY to offsetX
            else -> offsetX to offsetY
        }
        // Le décalage parcourt toute la marge, quel que soit le zoom.
        val cx = ((bw - cw) / 2f * (1f + ox)).roundToInt().coerceIn(0, bw - cw)
        val cy = ((bh - ch) / 2f * (1f + oy)).roundToInt().coerceIn(0, bh - ch)

        // Taille de sortie dans le sens d'affichage : largeur multipliée par l'étirement.
        var outW = (if (swap) ch else cw) * stretch
        var outH = (if (swap) cw else ch).toFloat()
        val scale = MAX_SIDE / max(outW, outH)
        if (scale < 1f) { outW *= scale; outH *= scale }
        val dispW = even(outW.roundToInt()).coerceAtLeast(2)
        val dispH = even(outH.roundToInt()).coerceAtLeast(2)

        val out = buf.cropAndScale(cx, cy, cw, ch, if (swap) dispH else dispW, if (swap) dispW else dispH)
        return VideoFrame(out, frame.rotation, frame.timestampNs)
    }

    companion object {
        /** Zoom à partir duquel l'image remplit toute la zone d'affichage (plus de bandes noires). */
        fun fillZoom(imageRatio: Float, viewportRatio: Float): Float =
            max(imageRatio / viewportRatio, viewportRatio / imageRatio)

        /**
         * Cran du zoom aux doigts : près de [fill] (remplissage exact), ramène à [fill].
         * Quand [fill] est proche de 1, on compare aux deux : sinon on ne pourrait plus
         * revenir à l'image entière.
         */
        fun detent(zoom: Float, fill: Float): Float = when {
            fill > MAX_ZOOM -> zoom
            abs(zoom / fill - 1f) <= DETENT && zoom >= sqrt(fill) -> fill
            else -> zoom
        }

        /** Largeur du cran : 20 % autour du remplissage exact. */
        private const val DETENT = 0.2f

        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 4f
        const val MIN_STRETCH = 0.25f
        const val MAX_STRETCH = 4f
        const val MAX_OFFSET = 1f

        /** Plus grand côté de l'image produite (limite le coût si l'image est logicielle). */
        private const val MAX_SIDE = 1280f

        private fun even(v: Int) = v and 1.inv()
    }
}
