package com.jesterace.flosskeeper.data

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Finds the DMC colours that look closest to a given one, using the CIEDE2000 colour
 * difference (how different two colours look to the eye, not just how far apart the RGB numbers are).
 * Only as good as the swatch hex values in the colour list.
 */
class ColorMatch(private val colors: List<DmcColor>) {
    private val lab: Map<String, DoubleArray> = colors.associate { it.code to toLab(it.argb) }

    fun closest(target: DmcColor, count: Int = 6): List<DmcColor> {
        val t = lab[target.code] ?: toLab(target.argb)
        return colors.asSequence()
            .filter { it.code != target.code }
            .map { it to deltaE2000(t, lab.getValue(it.code)) }
            .sortedBy { it.second }
            .take(count)
            .map { it.first }
            .toList()
    }

    companion object {
        fun toLab(argb: Long): DoubleArray {
            fun lin(c: Long): Double {
                val v = c / 255.0
                return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
            }
            val r = lin(argb shr 16 and 0xFF); val g = lin(argb shr 8 and 0xFF); val b = lin(argb and 0xFF)
            val x = (0.4124 * r + 0.3576 * g + 0.1805 * b) / 0.95047
            val y = 0.2126 * r + 0.7152 * g + 0.0722 * b
            val z = (0.0193 * r + 0.1192 * g + 0.9505 * b) / 1.08883
            fun f(t: Double) = if (t > 216.0 / 24389) cbrt(t) else (24389.0 / 27 * t + 16) / 116
            val fx = f(x); val fy = f(y); val fz = f(z)
            return doubleArrayOf(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
        }

        fun deltaE2000(a: DoubleArray, b: DoubleArray): Double {
            val (l1, a1, b1) = Triple(a[0], a[1], a[2])
            val (l2, a2, b2) = Triple(b[0], b[1], b[2])
            val c1 = sqrt(a1 * a1 + b1 * b1); val c2 = sqrt(a2 * a2 + b2 * b2)
            val cBar7 = ((c1 + c2) / 2).pow(7)
            val g = 0.5 * (1 - sqrt(cBar7 / (cBar7 + 25.0.pow(7))))
            val a1p = a1 * (1 + g); val a2p = a2 * (1 + g)
            val c1p = sqrt(a1p * a1p + b1 * b1); val c2p = sqrt(a2p * a2p + b2 * b2)
            fun hue(bb: Double, ap: Double): Double {
                if (bb == 0.0 && ap == 0.0) return 0.0
                val h = Math.toDegrees(atan2(bb, ap)); return if (h < 0) h + 360 else h
            }
            val h1 = hue(b1, a1p); val h2 = hue(b2, a2p)
            val dL = l2 - l1; val dC = c2p - c1p
            val dh = when {
                c1p * c2p == 0.0 -> 0.0
                abs(h2 - h1) <= 180 -> h2 - h1
                h2 - h1 > 180 -> h2 - h1 - 360
                else -> h2 - h1 + 360
            }
            val dH = 2 * sqrt(c1p * c2p) * sin(Math.toRadians(dh / 2))
            val lBar = (l1 + l2) / 2; val cBar = (c1p + c2p) / 2
            val hBar = when {
                c1p * c2p == 0.0 -> h1 + h2
                abs(h1 - h2) <= 180 -> (h1 + h2) / 2
                h1 + h2 < 360 -> (h1 + h2 + 360) / 2
                else -> (h1 + h2 - 360) / 2
            }
            val t = 1 - 0.17 * cos(Math.toRadians(hBar - 30)) + 0.24 * cos(Math.toRadians(2 * hBar)) +
                0.32 * cos(Math.toRadians(3 * hBar + 6)) - 0.20 * cos(Math.toRadians(4 * hBar - 63))
            val sl = 1 + 0.015 * (lBar - 50).pow(2) / sqrt(20 + (lBar - 50).pow(2))
            val sc = 1 + 0.045 * cBar; val sh = 1 + 0.015 * cBar * t
            val dTheta = 30 * exp(-((hBar - 275) / 25).pow(2))
            val cBarP7 = cBar.pow(7)
            val rt = -2 * sqrt(cBarP7 / (cBarP7 + 25.0.pow(7))) * sin(Math.toRadians(2 * dTheta))
            val x = dL / sl; val y = dC / sc; val z = dH / sh
            return sqrt(x * x + y * y + z * z + rt * y * z)
        }
    }
}
