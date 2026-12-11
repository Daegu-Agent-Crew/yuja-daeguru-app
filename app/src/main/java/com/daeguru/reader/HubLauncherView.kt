package com.daeguru.reader

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors

/**
 * 허브(더보기) 탭의 카드형 런처(v1.5 1번 기능).
 *
 * 하단 탭은 6칸이 한계라 새 화면을 계속 넣을 수 없다. 그래서 6번째 탭은 **카드 목록**이 되고,
 * 카드를 누르면 [Listener.onCardSelected]로 알려 주면 [MainActivity]가 그 URL을 허브 탭의 WebView에
 * 연다. 게임 카드는 [Listener.onGameSelected]로 구분해 몰입 모드로 들어간다.
 *
 * - 맨 위에 사용자가 강조한 **게임 참고자료·학습만화** 카드를 브랜드 테두리로 강조한다.
 * - 카드·게임·탭 목록은 모두 [HUB_CARDS]·[HUB_GAMES]·[TABS] 데이터에서 만든다(새 사이트는 데이터 한 줄).
 * - 화면에 들어가는 뷰를 코드로 그리므로 레이아웃 XML 없이도 라이트·야간 테마 색을 그대로 쓴다.
 */
class HubLauncherView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ScrollView(context, attrs) {

    interface Listener {
        /** 크루 사이트 카드를 눌렀다. */
        fun onCardSelected(card: HubCard)

        /** 게임 카드를 눌렀다 — 몰입 모드로 연다. */
        fun onGameSelected(card: HubCard)

        /** 기본 리더 탭 칩을 눌렀다(탭 id). */
        fun onTabSelected(tabId: String)
    }

    var listener: Listener? = null

    private val column = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(10), dp(16), dp(28))
    }

    private val cards = LinkedHashMap<String, View>()
    private val games = LinkedHashMap<String, View>()
    private val chips = LinkedHashMap<String, View>()

    private val primary = MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimary)
    private val onSurface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface)
    private val onSurfaceVariant =
        MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant)
    private val surface = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurface)
    private val surfaceVariant =
        MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceVariant)

    init {
        isFillViewport = true
        setBackgroundColor(surface)
        addView(column, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        bind(HUB_CARDS, HUB_GAMES, TABS.filter { !it.isHub })
    }

    /** 카드·게임·탭 목록을 다시 그린다. */
    fun bind(cards: List<HubCard>, games: List<HubCard>, tabs: List<ReaderTab>) {
        column.removeAllViews()
        this.cards.clear()
        this.games.clear()
        this.chips.clear()

        column.addView(
            text(
                context.getString(R.string.hub_intro),
                12f, onSurfaceVariant, Typeface.NORMAL
            ).apply { setLineSpacing(dp(3).toFloat(), 1f) }
        )

        column.addView(sectionTitle(context.getString(R.string.hub_section_featured)))
        cards.filter { it.featured }.forEach { column.addView(cardView(it, featured = true)) }

        val rest = cards.filter { !it.featured }
        if (rest.isNotEmpty()) {
            column.addView(sectionTitle(context.getString(R.string.hub_section_sites)))
            rest.forEach { column.addView(cardView(it, featured = false)) }
        }

        if (games.isNotEmpty()) {
            column.addView(sectionTitle(context.getString(R.string.hub_section_games)))
            column.addView(
                text(
                    context.getString(R.string.hub_games_note),
                    11f, onSurfaceVariant, Typeface.NORMAL
                ).apply { setPadding(0, 0, 0, dp(8)) }
            )
            games.forEach { column.addView(gameRow(it)) }
        }

        if (tabs.isNotEmpty()) {
            column.addView(sectionTitle(context.getString(R.string.hub_section_tabs)))
            column.addView(tabChips(tabs))
        }
    }

    // ---------------------------------------------------------------- 카드

    private fun cardView(card: HubCard, featured: Boolean): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(13), dp(14), dp(13))
        }
        row.addView(emojiBadge(card.emoji, featured))

        val texts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        texts.addView(text(card.title, 15.5f, onSurface, Typeface.BOLD))
        texts.addView(
            text(card.subtitle, 11.5f, onSurfaceVariant, Typeface.NORMAL).apply {
                maxLines = 2
                setPadding(0, dp(2), 0, 0)
            }
        )
        if (!card.badge.isNullOrBlank()) texts.addView(badge(card.badge))
        row.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        if (featured) row.addView(arrow("▶", primary))

        val view = MaterialCardView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
            radius = dp(18).toFloat()
            strokeWidth = dp(if (featured) 2 else 1)
            strokeColor = if (featured) primary else ColorUtils.setAlphaComponent(onSurfaceVariant, 60)
            setCardBackgroundColor(
                if (featured) ColorUtils.blendARGB(surface, primary, 0.10f) else surface
            )
            isClickable = true
            isFocusable = true
            contentDescription = "${card.title} · ${card.subtitle}"
            addView(row)
            setOnClickListener { listener?.onCardSelected(card) }
        }
        cards[card.id] = view
        return view
    }

    private fun gameRow(card: HubCard): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        row.addView(emojiBadge(card.emoji, false))
        val texts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }
        texts.addView(text(card.title, 14f, onSurface, Typeface.BOLD))
        texts.addView(
            text(card.subtitle, 11f, onSurfaceVariant, Typeface.NORMAL).apply {
                maxLines = 1
                setPadding(0, dp(1), 0, 0)
            }
        )
        row.addView(texts, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(arrow("▶", primary))

        val view = MaterialCardView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(6) }
            radius = dp(14).toFloat()
            strokeWidth = dp(1)
            strokeColor = ColorUtils.setAlphaComponent(onSurfaceVariant, 45)
            setCardBackgroundColor(surface)
            isClickable = true
            isFocusable = true
            contentDescription = "${card.title} · ${card.badge ?: "게임"} · 몰입 모드로 열기"
            addView(row)
            setOnClickListener { listener?.onGameSelected(card) }
        }
        games[card.id] = view
        return view
    }

    private fun tabChips(tabs: List<ReaderTab>): View {
        val strip = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        tabs.forEach { tab ->
            val chip = TextView(context).apply {
                text = "${tab.shortTitle}"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(onSurface)
                gravity = Gravity.CENTER
                setPadding(dp(13), dp(7), dp(13), dp(7))
                background = GradientDrawable().apply {
                    cornerRadius = dp(16).toFloat()
                    setColor(surfaceVariant)
                }
                isClickable = true
                isFocusable = true
                contentDescription = "${tab.title} 탭 열기"
                setOnClickListener { listener?.onTabSelected(tab.id) }
            }
            chips[tab.id] = chip
            strip.addView(
                chip,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { rightMargin = dp(8) }
            )
        }
        return HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(strip)
        }
    }

    // ---------------------------------------------------------------- 작은 조각

    private fun sectionTitle(text: String): TextView = textView(text, 13f, primary, Typeface.BOLD).apply {
        setPadding(0, dp(14), 0, dp(8))
    }

    private fun emojiBadge(emoji: String, featured: Boolean): TextView = TextView(context).apply {
        text = emoji
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        gravity = Gravity.CENTER
        layoutParams = LinearLayout.LayoutParams(dp(42), dp(42))
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(
                if (featured) ColorUtils.setAlphaComponent(primary, 32)
                else ColorUtils.setAlphaComponent(surfaceVariant, 255)
            )
        }
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun badge(label: String): TextView = TextView(context).apply {
        text = label
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
        setTextColor(primary)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setPadding(dp(7), dp(2), dp(7), dp(2))
        background = GradientDrawable().apply {
            cornerRadius = dp(8).toFloat()
            setColor(ColorUtils.setAlphaComponent(primary, 28))
        }
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = dp(5)
        layoutParams = lp
    }

    private fun arrow(symbol: String, color: Int): TextView = TextView(context).apply {
        text = symbol
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        setTextColor(color)
        setPadding(dp(8), 0, 0, 0)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun text(value: String, size: Float, color: Int, style: Int): TextView =
        textView(value, size, color, style)

    private fun textView(value: String, size: Float, color: Int, style: Int): TextView =
        TextView(context).apply {
            text = value
            setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            setTextColor(color)
            typeface = Typeface.create("sans-serif", style)
            includeFontPadding = false
        }

    private fun dp(value: Float): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun dp(value: Int): Int = dp(value.toFloat())

    // ---------------------------------------------------------------- 테스트용 접근

    internal fun cardView(id: String): View? = cards[id]

    internal fun gameView(id: String): View? = games[id]

    internal fun tabChip(id: String): View? = chips[id]

    internal val cardCount: Int get() = cards.size
}
