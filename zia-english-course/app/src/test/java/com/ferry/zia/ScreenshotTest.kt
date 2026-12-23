package com.ferry.zia

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Menjalankan app sungguhan di JVM dan menyimpan PNG tiap layar ke app/build/screens/. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()

    private fun settle() = rule.mainClock.advanceTimeBy(600)

    private fun shot(name: String) {
        settle()
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        val f = File("build/screens/$name.png")
        f.parentFile!!.mkdirs()
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun click(text: String) {
        rule.onNodeWithText(text).performClick()
        settle()
    }

    @Test
    fun tour() {
        // Jam dibekukan: animasi/jaringan tidak membuat uji menunggu tanpa akhir.
        rule.mainClock.autoAdvance = false
        rule.setContent { ZiaTheme { Surface(Modifier.fillMaxSize()) { App() } } }
        shot("01_home")

        click("STEP 1")
        shot("02_vocab")
        click("DIALOGUE")
        shot("03_dialogue")
        click("QUIZ")
        shot("04_quiz")

        val q = lessons[0].quiz
        val wrong = q[0].options[(q[0].answer + 1) % q[0].options.size]
        click(wrong)
        shot("05_quiz_wrong")
        click("LANJUT")
        click(q[1].options[q[1].answer])
        shot("06_quiz_right")

        click("←")
        click("Stories & Radio")
        shot("07_stories")
        click(radioShows[0].title)
        shot("08_radio")
        click("←")
        click("←")
        click("Talk with AI")
        shot("09_talk")
    }
}
