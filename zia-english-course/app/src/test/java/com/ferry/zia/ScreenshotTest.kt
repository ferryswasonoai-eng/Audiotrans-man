package com.ferry.zia

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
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
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun settle() = rule.mainClock.advanceTimeBy(600)

    private fun shot(name: String) {
        settle()
        val v = rule.activity.window.decorView
        val w = if (v.width > 0) v.width else 1233
        val h = if (v.height > 0) v.height else 2673
        if (v.width == 0) {
            v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
            v.layout(0, 0, w, h)
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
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

    /** Pengguna yang sudah lulus 128 step: beranda harus terbuka di step 129 dan step 130 terkunci. */
    @Test
    fun advancedLearner() {
        val progress = Progress(rule.activity.applicationContext)
        for (n in 1..128) progress.save(n, 5)
        rule.mainClock.autoAdvance = false
        rule.setContent { ZiaTheme { Surface(Modifier.fillMaxSize()) { App() } } }
        shot("10_home_step129")
        click("STEP 129")
        click("QUIZ")
        shot("11_quiz_step129")
    }
}
