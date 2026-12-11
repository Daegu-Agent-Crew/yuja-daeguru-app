package com.daeguru.reader

import android.app.Activity
import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File
import java.io.FileOutputStream

/**
 * v1.6 렌더 확인 — 화면 정보 시트와, 주소가 따라 바뀐 상단 앱바를 실제 그래픽스로 그려 PNG로 남긴다.
 *
 * 남길 폴더는 환경 변수 `DAEGURU_SHOTS`로 바꿀 수 있고, 없으면 `build/screenshots`에 쓴다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageInfoRenderTest {

    private fun outDir(): File =
        File(System.getenv("DAEGURU_SHOTS") ?: "build/screenshots").apply { mkdirs() }

    private fun draw(view: View, name: String, width: Int, height: Int) {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, width, height)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        view.draw(canvas)
        val file = File(outDir(), name)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("saved ${file.absolutePath} ${bitmap.width}x${bitmap.height}")
    }

    private fun shot(activity: Activity, name: String, width: Int = 1080, height: Int = 1920) {
        draw(activity.findViewById(android.R.id.content), name, width, height)
    }

    private fun sheetShot(name: String, width: Int = 1080, height: Int = 1920) {
        val dialog: Dialog = ShadowDialog.getLatestDialog()
        draw(dialog.window!!.decorView, name, width, height)
    }

    private fun launch(): MainActivity =
        Robolectric.buildActivity(MainActivity::class.java).setup().get()

    @Test
    fun renderPageInfoOnReaderTab() {
        val activity = launch()
        // 요구사항 관리 = 해시 라우팅(#/requests). 전체 주소가 프래그먼트까지 남는 것을 눈으로 확인한다.
        activity.findViewById<BottomTabBar>(R.id.bottom_tabs).getChildAt(4).performClick()
        activity.currentWebView()?.let { web ->
            shadowOf(web).webChromeClient.onReceivedTitle(web, "요구사항 관리 · CLE2")
        }
        activity.showPageInfo()
        sheetShot("yuja-daeguru-v16-pageinfo.png")
    }

    @Test
    fun renderPageInfoOnHubHome() {
        val activity = launch()
        val bar = activity.findViewById<BottomTabBar>(R.id.bottom_tabs)
        bar.getChildAt(TABS.lastIndex).performClick()
        activity.showPageInfo()
        sheetShot("yuja-daeguru-v16-pageinfo-hub.png")
    }

    @Test
    @Config(qualifiers = "w320dp-h568dp-xhdpi")
    fun renderPageInfoOnSmallScreen() {
        val activity = launch()
        activity.findViewById<BottomTabBar>(R.id.bottom_tabs).getChildAt(4).performClick()
        activity.showPageInfo()
        sheetShot("yuja-daeguru-v16-pageinfo-320dp.png", 640, 1136)
    }

    @Test
    fun renderAppBarWithLiveAddress() {
        val activity = launch()
        activity.findViewById<BottomTabBar>(R.id.bottom_tabs).getChildAt(4).performClick()
        val web = activity.currentWebView()!!
        // 페이지 안에서 더 들어간 화면 — 상단 부제가 그 주소로 바뀐 모습.
        val inner = "https://daegu-agent-crew.github.io/creative-loop-engineering2/#/requests/req-42?tab=log"
        web.loadUrl(inner)
        val client = shadowOf(web).webViewClient
        client.onPageStarted(web, inner, null)
        client.doUpdateVisitedHistory(web, inner, false)
        shadowOf(web).webChromeClient.onReceivedTitle(web, "요구사항 REQ-42 · 처리 기록")
        // 웹뷰 내용은 하네스에서 그릴 수 없으니 앱 크롬(상단 제목·주소)만 확인한다.
        web.visibility = View.INVISIBLE
        shot(activity, "yuja-daeguru-v16-appbar.png")
    }
}
