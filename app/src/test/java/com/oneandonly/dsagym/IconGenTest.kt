package com.oneandonly.dsagym

import java.awt.BasicStroke
import java.awt.Color
import java.awt.RenderingHints
import java.awt.geom.Arc2D
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import org.junit.Test

/**
 * Renders the legacy launcher icons (API 24 and 25, which cannot use the adaptive vector) from
 * the same geometry as ic_launcher_foreground.xml, so the two can never look like different apps.
 */
class IconGenTest {

    private val charcoal = Color(0x16, 0x18, 0x1B)
    private val ringBase = Color(0x32, 0x37, 0x3D)
    private val clay = Color(0xC9, 0xA2, 0x27)
    private val sage = Color(0x7F, 0xA8, 0x8C)

    private fun render(px: Int, round: Boolean): BufferedImage {
        val img = BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)

        // The vector is authored in a 108 unit viewport. Legacy icons are not masked by the
        // launcher, so the art is scaled to sit in the same place the adaptive one lands.
        val s = px / 108.0
        fun u(v: Double) = (v * s).toFloat()

        g.color = charcoal
        g.fill(
            if (round) Ellipse2D.Double(0.0, 0.0, px.toDouble(), px.toDouble())
            else RoundRectangle2D.Double(0.0, 0.0, px.toDouble(), px.toDouble(), px * 0.18, px * 0.18)
        )

        g.color = ringBase
        g.stroke = BasicStroke(u(3.5))
        g.draw(Ellipse2D.Double((24 * s), (24 * s), (60 * s), (60 * s)))

        // 270 degrees, starting at the top and sweeping clockwise. Java2D angles are
        // counter-clockwise from 3 o'clock, so the top is 90 and the sweep is negative.
        g.color = clay
        g.stroke = BasicStroke(u(3.5), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.draw(Arc2D.Double((24 * s), (24 * s), (60 * s), (60 * s), 90.0, -270.0, Arc2D.OPEN))

        g.color = sage
        fun bar(x1: Double, y1: Double, x2: Double, y2: Double, w: Double) {
            g.stroke = BasicStroke(u(w), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
            g.draw(Line2D.Double(x1 * s, y1 * s, x2 * s, y2 * s))
        }
        bar(45.0, 54.0, 63.0, 54.0, 6.0)
        bar(42.0, 46.0, 42.0, 62.0, 7.0)
        bar(66.0, 46.0, 66.0, 62.0, 7.0)
        bar(35.0, 49.0, 35.0, 59.0, 5.5)
        bar(73.0, 49.0, 73.0, 59.0, 5.5)

        g.dispose()
        return img
    }

    @Test
    fun `generate legacy launcher icons`() {
        val res = File("src/main/res")
        val densities = mapOf(
            "mdpi" to 48, "hdpi" to 72, "xhdpi" to 96, "xxhdpi" to 144, "xxxhdpi" to 192
        )
        densities.forEach { (density, px) ->
            val dir = File(res, "mipmap-$density")
            dir.mkdirs()
            ImageIO.write(render(px, false), "png", File(dir, "ic_launcher.png"))
            ImageIO.write(render(px, true), "png", File(dir, "ic_launcher_round.png"))
            // The stock robot must go, or the old webp wins the resource lookup.
            File(dir, "ic_launcher.webp").delete()
            File(dir, "ic_launcher_round.webp").delete()
            println("WROTE ${dir.name}: ${px}px")
        }

        // A play store / readme sized one, handy for the repo.
        val hero = File(res.parentFile.parentFile.parentFile, "docs")
        hero.mkdirs()
        ImageIO.write(render(512, false), "png", File(hero, "logo.png"))
        println("WROTE docs/logo.png: 512px  ->  ${File(hero, "logo.png").absolutePath}")
    }
}
