package ca.uqac.mobile.dioramaportal

import org.junit.Assert.assertEquals
import org.junit.Test

/** Le zoom agrandit l'image sans la déformer et remplit la zone avant de rogner (comme YouTube). */
class PortalShapeTest {
    private val portrait = 3f / 4f
    private val wide = 16f / 9f

    private fun check(zoom: Float, image: Float, viewport: Float, fx: Float, fy: Float) {
        val (x, y) = PortalShape(zoom = zoom).visibleFractions(image, viewport)
        assertEquals(fx, x, 1e-4f)
        assertEquals(fy, y, 1e-4f)
    }

    @Test fun sansZoom_imageEntiere() {
        check(1f, portrait, wide, 1f, 1f)
        check(1f, wide, portrait, 1f, 1f)
        check(1f, portrait, portrait, 1f, 1f)
    }

    @Test fun zoomModere_rogneSeulementLAxePlein() {
        check(1.5f, portrait, wide, 1f, 1f / 1.5f)
        check(1.5f, wide, portrait, 1f / 1.5f, 1f)
    }

    @Test fun zoomDeRemplissage_formatDeLaZone() {
        for ((image, viewport) in listOf(portrait to wide, wide to portrait)) {
            val fill = PortalShape.fillZoom(image, viewport)
            for (zoom in listOf(fill, fill * 1.4f)) { // au-delà, la zone reste remplie
                val (x, y) = PortalShape(zoom = zoom).visibleFractions(image, viewport)
                assertEquals(viewport, image * x / y, 1e-4f)
            }
        }
    }

    @Test fun cran_ramenePresDuRemplissage() {
        assertEquals(2f, PortalShape.detent(1.7f, 2f), 0f)
        assertEquals(2f, PortalShape.detent(2.3f, 2f), 0f)
        assertEquals(1.4f, PortalShape.detent(1.4f, 2f), 0f)
        assertEquals(3f, PortalShape.detent(3f, 2f), 0f)
    }

    @Test fun cran_imageEntiereToujoursAccessible() {
        assertEquals(1f, PortalShape.detent(1f, 1.1f), 0f)
        assertEquals(1.1f, PortalShape.detent(1.07f, 1.1f), 0f)
    }

    @Test fun glissement_suitLeDoigtSurLAxeQuiDepasse() {
        // Image carrée dans 2000×1000, zoom 2 : 2000×2000 affichés, marge verticale de 1000.
        val s = PortalShape(zoom = 2f).panned(300f, 100f, 1f, 2000f, 1000f)
        assertEquals(0f, s.offsetX, 0f)
        assertEquals(-0.2f, s.offsetY, 1e-4f) // 100 px vers le bas
        // Zoom 3 : marge horizontale de 1000 aussi, et butée aux bords.
        val t = PortalShape(zoom = 3f).panned(-100f, 99999f, 1f, 2000f, 1000f)
        assertEquals(0.2f, t.offsetX, 1e-4f)
        assertEquals(-1f, t.offsetY, 0f)
    }

    @Test fun glissement_sansZoom_aucunEffet() =
        assertEquals(PortalShape(), PortalShape().panned(50f, 50f, portrait, 2000f, 1000f))

    @Test fun zoneInconnue_rogneLesDeuxAxes() = check(2f, portrait, 0f, 0.5f, 0.5f)
}
