package com.jesterace.flosskeeper

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws the home screen icon as launchers show it: round, rounded square, themed, and small. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "xxhdpi")
class IconScreenshotTest {
    @Test fun launcherIcon() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val icon = app.getDrawable(app.applicationInfo.icon) as AdaptiveIconDrawable
        assertNotNull(icon.monochrome)

        val sheet = Bitmap.createBitmap(1160, 360, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet).apply { drawColor(Color.WHITE) }

        fun draw(x: Float, size: Int, round: Boolean, themed: Boolean = false) {
            canvas.save()
            canvas.translate(x, (360 - size) / 2f)
            val s = size.toFloat()
            canvas.clipPath(Path().apply {
                if (round) addCircle(s / 2, s / 2, s / 2, Path.Direction.CW)
                else addRoundRect(0f, 0f, s, s, s * 0.22f, s * 0.22f, Path.Direction.CW)
            })
            // Launchers show the middle 72 of the 108 units.
            val extra = size / 4
            val layers = if (themed) {
                canvas.drawColor(Color.rgb(0x2B, 0x3A, 0x4A))
                listOf(icon.monochrome!!.mutate().apply { setTint(Color.rgb(0xC5, 0xDD, 0xF5)) })
            } else listOf(icon.background, icon.foreground)
            layers.forEach { it.setBounds(-extra, -extra, size + extra, size + extra); it.draw(canvas) }
            canvas.restore()
        }
        draw(30f, 300, round = true)
        draw(360f, 300, round = false)
        draw(690f, 300, round = true, themed = true)
        draw(1040f, 96, round = true)
        sheet.captureRoboImage("screenshots/app/launcher_icon.png")
    }
}
