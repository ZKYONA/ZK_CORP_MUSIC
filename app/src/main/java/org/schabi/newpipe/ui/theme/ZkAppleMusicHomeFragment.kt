package org.schabi.newpipe.ui.theme

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.TextUtils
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
import androidx.preference.PreferenceManager
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.schedulers.Schedulers
import org.schabi.newpipe.R
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.ui.theme.ZkGlassDrawable.dpToPx
import org.schabi.newpipe.util.ExtractorHelper
import org.schabi.newpipe.util.NavigationHelper
import org.schabi.newpipe.util.ServiceHelper
import org.schabi.newpipe.util.image.CoilHelper

/**
 * Pure Apple Music / Spotify style Home screen with 2x2 quick-access grid
 * and horizontal album-style carousels.
 */
class ZkAppleMusicHomeFragment : Fragment() {
    private val requests = CompositeDisposable()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val ctx = requireContext()
        val pad = dpToPx(ctx, 16f).toInt()

        val scroll = ScrollView(ctx).apply {
            isVerticalScrollBarEnabled = false
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(29, 14, 27), Color.rgb(12, 12, 18), Color.BLACK)
            )
        }

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, dpToPx(ctx, 12f).toInt(), pad, dpToPx(ctx, 90f).toInt())
        }

        root.addView(
            TextView(ctx).apply {
                text = "ZK CORP  •  MUSIC"
                textSize = 11f
                letterSpacing = 0.18f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#FF6B81"))
                setPadding(0, 0, 0, dpToPx(ctx, 5f).toInt())
            }
        )

        root.addView(
            TextView(ctx).apply {
                text = "Escuchar ahora"
                textSize = 32f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                setPadding(0, 0, 0, dpToPx(ctx, 4f).toInt())
            }
        )
        root.addView(
            TextView(ctx).apply {
                text = "Encuentra tu próxima canción"
                textSize = 15f
                setTextColor(Color.parseColor("#B9ADB8"))
                setPadding(0, 0, 0, dpToPx(ctx, 22f).toInt())
            }
        )

        // Quick access uses the same vector language as the native player controls.
        val gridItems = listOf(
            Triple("Para ti", "musica recomendada", R.drawable.ic_stars),
            Triple("Éxitos", "Billboard Hot 100", R.drawable.ic_trending_up),
            Triple("Chile", "top 50 chile musica", R.drawable.ic_music_note),
            Triple("Novedades", "nuevos lanzamientos musica", R.drawable.ic_radio)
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
                val (label, query, iconRes) = gridItems[rowIdx * 2 + colIdx]
                val card = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(
                        dpToPx(ctx, 12f).toInt(),
                        dpToPx(ctx, 16f).toInt(),
                        dpToPx(ctx, 12f).toInt(),
                        dpToPx(ctx, 16f).toInt()
                    )
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#34232F"))
                        cornerRadius = dpToPx(ctx, 14f)
                        setStroke(dpToPx(ctx, 1f).toInt(), Color.parseColor("#55404F"))
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply {
                        if (colIdx == 0) marginEnd = dpToPx(ctx, 10f).toInt()
                    }
                    setOnClickListener { openQuery(query) }
                }
                card.addView(
                    ImageView(ctx).apply {
                        setImageResource(iconRes)
                        setColorFilter(Color.parseColor("#FF6B81"))
                        contentDescription = null
                        layoutParams = LinearLayout.LayoutParams(
                            dpToPx(ctx, 22f).toInt(),
                            dpToPx(ctx, 22f).toInt()
                        ).apply { marginEnd = dpToPx(ctx, 10f).toInt() }
                    }
                )
                card.addView(
                    TextView(ctx).apply {
                        text = label
                        textSize = 15f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(Color.WHITE)
                        maxLines = 1
                    }
                )
                card.contentDescription = "Buscar $label"
                row.addView(card)
            }
            root.addView(row)
        }

        addLiveSection(
            root,
            "Música popular en Chile · YouTube",
            "canciones populares chile official audio",
            ServiceList.YouTube.serviceId
        )
        addLiveSection(
            root,
            "Éxitos globales · YouTube",
            "global music hits official audio",
            ServiceList.YouTube.serviceId
        )
        addLiveSection(
            root,
            "Descubre artistas · SoundCloud",
            "new music",
            ServiceList.SoundCloud.serviceId
        )
        addLiveSection(
            root,
            "Música independiente · Bandcamp",
            "electronic",
            ServiceList.Bandcamp.serviceId
        )

        scroll.addView(root)
        return scroll
    }

    private fun addLiveSection(
        parent: LinearLayout,
        sectionTitle: String,
        query: String,
        serviceId: Int
    ) {
        val ctx = requireContext()
        parent.addView(
            TextView(ctx).apply {
                text = sectionTitle
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                setPadding(0, dpToPx(ctx, 22f).toInt(), 0, dpToPx(ctx, 14f).toInt())
            }
        )

        val hScroll = HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
        }
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        hScroll.addView(row)
        parent.addView(hScroll)
        val loading = TextView(ctx).apply {
            text = "Cargando canciones…"
            setTextColor(Color.LTGRAY)
            setPadding(0, dpToPx(ctx, 24f).toInt(), 0, dpToPx(ctx, 24f).toInt())
        }
        row.addView(loading)
        requests.add(
            ExtractorHelper.searchFor(serviceId, query, emptyList(), "")
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe({ result ->
                    if (!isAdded) return@subscribe
                    row.removeAllViews()
                    val reduceMotion = PreferenceManager.getDefaultSharedPreferences(ctx)
                        .getBoolean("zk_reduce_effects", false)
                    result.relatedItems.filterIsInstance<StreamInfoItem>()
                        .filter { it.duration in 30L..900L }
                        .take(8)
                        .forEachIndexed { index, item ->
                            addStreamCard(row, item)
                            if (!reduceMotion) {
                                row.getChildAt(index).apply {
                                    alpha = 0f
                                    translationY = dpToPx(ctx, 12f)
                                    animate().alpha(1f).translationY(0f)
                                        .setStartDelay(index * 45L)
                                        .setDuration(220L).start()
                                }
                            }
                        }
                    if (row.childCount == 0) {
                        loading.apply {
                            text = "Sin resultados. Toca para buscar."
                            setOnClickListener { openQuery(query, serviceId) }
                            row.addView(this)
                        }
                    }
                }, {
                    if (isAdded) {
                        loading.apply {
                            text = "No se pudo cargar. Toca para buscar."
                            setOnClickListener { openQuery(query, serviceId) }
                        }
                    }
                })
        )
    }

    private fun addStreamCard(row: LinearLayout, item: StreamInfoItem) {
        val ctx = requireContext()
        val cardSize = dpToPx(ctx, 148f).toInt()
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                cardSize,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dpToPx(ctx, 12f).toInt()
            }
            setOnClickListener {
                NavigationHelper.openVideoDetail(
                    ctx,
                    item.serviceId,
                    item.url,
                    item.name,
                    null,
                    false
                )
            }
        }

        val artBox = ImageView(ctx).apply {
            CoilHelper.loadThumbnail(this, item.thumbnails)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#322932"))
                cornerRadius = dpToPx(ctx, 14f)
            }
            clipToOutline = true
            contentDescription = "Carátula de ${item.name}"
            layoutParams = LinearLayout.LayoutParams(cardSize, cardSize).apply {
                bottomMargin = dpToPx(ctx, 8f).toInt()
            }
        }
        col.addView(artBox)

        col.addView(
            TextView(ctx).apply {
                text = item.name
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            }
        )

        col.addView(
            TextView(ctx).apply {
                text = item.uploaderName
                textSize = 12f
                setTextColor(Color.argb(180, 210, 210, 225))
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
        )

        row.addView(col)
    }

    override fun onDestroyView() {
        requests.clear()
        super.onDestroyView()
    }

    private fun openQuery(
        query: String,
        serviceId: Int = ServiceHelper.getSelectedServiceId(requireContext())
    ) {
        NavigationHelper.openSearchFragment(
            requireActivity().getSupportFragmentManager(),
            serviceId,
            query
        )
    }
}
