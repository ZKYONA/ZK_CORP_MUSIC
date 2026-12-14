package org.schabi.newpipe.ui.theme

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import org.schabi.newpipe.R
import org.schabi.newpipe.ui.theme.ZkGlassDrawable.dpToPx
import org.schabi.newpipe.util.NavigationHelper
import org.schabi.newpipe.util.ServiceHelper

/**
 * Pure Apple Music / Spotify style Home screen with 2x2 quick-access grid
 * and horizontal album-style carousels.
 */
class ZkAppleMusicHomeFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val ctx = requireContext()
        val pad = dpToPx(ctx, 16f).toInt()

        val scroll = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
        }

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, dpToPx(ctx, 12f).toInt(), pad, dpToPx(ctx, 90f).toInt())
        }

        // 1. Large Apple Music Header
        root.addView(
            TextView(ctx).apply {
                text = "Escuchar ahora"
                textSize = 28f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, dpToPx(ctx, 16f).toInt())
            }
        )

        // 2. Spotify-style 2x2 Quick Access Grid
        val gridItems = listOf(
            "🔥 Recomendado" to "musica recomendada 2026",
            "🏆 Billboard" to "Billboard Hot 100",
            "🇨🇱 Top Chile" to "top 50 chile musica",
            "📱 Shorts" to "music shorts"
        )
        for (rowIdx in 0..1) {
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dpToPx(ctx, 10f).toInt()
                }
            }
            for (colIdx in 0..1) {
                val (label, query) = gridItems[rowIdx * 2 + colIdx]
                val card = TextView(ctx).apply {
                    text = label
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(
                        dpToPx(ctx, 14f).toInt(),
                        dpToPx(ctx, 16f).toInt(),
                        dpToPx(ctx, 14f).toInt(),
                        dpToPx(ctx, 16f).toInt()
                    )
                    setBackgroundResource(R.drawable.zk_glass_card_bg)
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply {
                        if (colIdx == 0) marginEnd = dpToPx(ctx, 10f).toInt()
                    }
                    setOnClickListener { openQuery(query) }
                }
                row.addView(card)
            }
            root.addView(row)
        }

        // 3. Horizontal Carousel: Lo más escuchado en Chile
        addCarouselSection(
            root,
            "Lo más escuchado en Chile 🇨🇱",
            listOf(
                Triple("Top 50 Chile", "Éxitos actuales", "top 50 chile musica"),
                Triple("Urbano Chileno", "Lo más sonado", "musica urbana chile 2026"),
                Triple("Cumbia & Fiesta", "Mix Chile", "cumbia chilena mix"),
                Triple("Rock Latino", "Clásicos y nuevos", "rock latino exitos")
            )
        )

        // 4. Horizontal Carousel: Billboard & Últimos Lanzamientos
        addCarouselSection(
            root,
            "Billboard & Últimos Lanzamientos ✨",
            listOf(
                Triple("Billboard Hot 100", "Ranking mundial", "Billboard Hot 100"),
                Triple("Nuevos Lanzamientos", "Estrenos de hoy", "nuevos lanzamientos musica 2026"),
                Triple("Top Global 50", "Tendencias", "top 50 global musica"),
                Triple("Lo último escuchado", "Para ti", "lo ultimo en musica")
            )
        )

        scroll.addView(root)
        return scroll
    }

    private fun addCarouselSection(
        parent: LinearLayout,
        sectionTitle: String,
        items: List<Triple<String, String, String>>
    ) {
        val ctx = requireContext()
        parent.addView(
            TextView(ctx).apply {
                text = sectionTitle
                textSize = 20f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                setPadding(0, dpToPx(ctx, 18f).toInt(), 0, dpToPx(ctx, 12f).toInt())
            }
        )

        val hScroll = HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
        }
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val cardSize = dpToPx(ctx, 148f).toInt()
        for ((title, subtitle, query) in items) {
            val col = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    cardSize,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginEnd = dpToPx(ctx, 12f).toInt()
                }
                setOnClickListener { openQuery(query) }
            }

            val artBox = TextView(ctx).apply {
                text = "♫"
                textSize = 36f
                setTextColor(Color.parseColor("#FA243C"))
                gravity = Gravity.CENTER
                setBackgroundResource(R.drawable.zk_glass_card_bg)
                layoutParams = LinearLayout.LayoutParams(cardSize, cardSize).apply {
                    bottomMargin = dpToPx(ctx, 8f).toInt()
                }
            }
            col.addView(artBox)

            col.addView(
                TextView(ctx).apply {
                    text = title
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    maxLines = 1
                }
            )

            col.addView(
                TextView(ctx).apply {
                    text = subtitle
                    textSize = 12f
                    setTextColor(Color.argb(180, 210, 210, 225))
                    maxLines = 1
                }
            )

            row.addView(col)
        }

        hScroll.addView(row)
        parent.addView(hScroll)
    }

    private fun openQuery(query: String) {
        NavigationHelper.openSearchFragment(
            requireActivity().getSupportFragmentManager(),
            ServiceHelper.getSelectedServiceId(requireContext()),
            query
        )
    }
}
