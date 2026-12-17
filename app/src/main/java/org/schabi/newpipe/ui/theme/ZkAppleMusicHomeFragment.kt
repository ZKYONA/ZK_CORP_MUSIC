package org.schabi.newpipe.ui.theme

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.ImageView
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
                CoverCard("Top 50 Chile", "Explorar música chilena", "top 50 chile musica", R.drawable.zk_sakura),
                CoverCard("Urbano Chileno", "Explorar urbano", "musica urbana chile 2026", R.drawable.zk_antimagic),
                CoverCard("Cumbia & Fiesta", "Explorar cumbia", "cumbia chilena mix", R.drawable.zk_water),
                CoverCard("Rock Latino", "Explorar rock", "rock latino exitos", R.drawable.zk_wind)
            )
        )

        // 4. Horizontal Carousel: Billboard & Últimos Lanzamientos
        addCarouselSection(
            root,
            "Billboard & Últimos Lanzamientos ✨",
            listOf(
                CoverCard("Billboard Hot 100", "Explorar éxitos", "Billboard Hot 100", R.drawable.zk_stellar),
                CoverCard("Nuevos Lanzamientos", "Explorar estrenos", "nuevos lanzamientos musica 2026", R.drawable.zk_crystal),
                CoverCard("Top Global 50", "Explorar tendencias", "top 50 global musica", R.drawable.zk_wind),
                CoverCard("Música para ti", "Explorar música", "lo ultimo en musica", R.drawable.zk_sakura)
            )
        )

        scroll.addView(root)
        return scroll
    }

    private fun addCarouselSection(
        parent: LinearLayout,
        sectionTitle: String,
        items: List<CoverCard>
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
        for ((title, subtitle, query, artwork) in items) {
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

            val artBox = ImageView(ctx).apply {
                setImageResource(artwork)
                scaleType = ImageView.ScaleType.CENTER_CROP
                clipToOutline = true
                background = ZkGlassDrawable.createGlassSurface(ctx, ZkThemeEngine.getCurrentTheme(ctx))
                contentDescription = "Ilustración para $title"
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

    private data class CoverCard(
        val title: String,
        val subtitle: String,
        val query: String,
        val artwork: Int
    )

    private fun openQuery(query: String) {
        NavigationHelper.openSearchFragment(
            requireActivity().getSupportFragmentManager(),
            ServiceHelper.getSelectedServiceId(requireContext()),
            query
        )
    }
}
