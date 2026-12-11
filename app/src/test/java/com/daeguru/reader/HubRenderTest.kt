package com.daeguru.reader

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * 렌더 확인용 — 허브 카드 목록과 몰입 모드 화면을 실제 그래픽스로 그려 PNG로 남긴다.
 *
 * 남길 폴더는 환경 변수 `DAEGURU_SHOTS`로 바꿀 수 있고, 없으면 `build/screenshots`에 쓴다.
 * 웹뷰 내용은 하네스에서 그릴 수 없으므로 그 부분만 비워 둔다(앱 크롬·카드가 확인 대상).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HubRenderTest {

    private fun outDir(): File =
        File(System.getenv("DAEGURU_SHOTS") ?: "build/screenshots").apply { mkdirs() }

    private fun shot(activity: Activity, name: String, width: Int, height: Int) {
        val root = activity.findViewById<View>(android.R.id.content)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        root.layout(0, 0, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        root.draw(canvas)
        val file = File(outDir(), name)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("saved ${file.absolutePath} ${bitmap.width}x${bitmap.height}")
    }

    @Test
    fun renderHubCards() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val bar = activity.findViewById<BottomTabBar>(R.id.bottom_tabs)
        bar.getChildAt(TABS.lastIndex).performClick()
        // 허브 카드 목록은 네이티브 뷰라 그대로 그려진다(웹뷰는 GONE).
        shot(activity, "v15-hub.png", 1080, 1920)
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun renderHubOnSmallScreen() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val bar = activity.findViewById<BottomTabBar>(R.id.bottom_tabs)
        bar.getChildAt(TABS.lastIndex).performClick()
        shot(activity, "v15-hub-320dp.png", 640, 1136)
    }

    @Test
    fun renderFeedbackSheetWithDetectedRepo() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val bar = activity.findViewById<BottomTabBar>(R.id.bottom_tabs)
        bar.getChildAt(TABS.lastIndex).performClick()
        val hub = activity.findViewById<HubLauncherView>(R.id.hub_launcher)
        hub.cardView("polymarket")!!.performClick()
        activity.showFeedbackSheet()
        val dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        val decor = dialog.window!!.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY)
        )
        decor.layout(0, 0, 1080, 1920)
        val bitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        decor.draw(canvas)
        val file = File(outDir(), "v15-feedback.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("saved ${file.absolutePath}")
    }

    @Test
    fun renderImmersiveGame() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val bar = activity.findViewById<BottomTabBar>(R.id.bottom_tabs)
        bar.getChildAt(TABS.lastIndex).performClick()
        val hub = activity.findViewById<HubLauncherView>(R.id.hub_launcher)
        hub.gameView("lanebound-3d")!!.performClick()
        // 웹뷰(게임 캔버스)는 하네스에서 그릴 수 없어 비우고, 게임 배경색으로 칠해 둔다.
        activity.currentWebView()?.let { web ->
            web.visibility = View.INVISIBLE
            (web.parent as? View)?.setBackgroundColor(0xFF101018.toInt())
        }
        shot(activity, "v15-immersive.png", 1080, 1920)
    }
}
