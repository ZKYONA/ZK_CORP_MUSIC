package org.schabi.newpipe.ui.theme

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.schabi.newpipe.ui.theme.ZkGlassDrawable.dpToPx

/**
 * Interactive Theme Studio dialog allowing 1-tap switching between the 6 independent themes.
 */
class ZkThemeSelectorDialog(
    context: Context,
    private val onThemeSelected: (ZkThemeEngine.ZkTheme) -> Unit
) : Dialog(context) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)

        val currentTheme = ZkThemeEngine.getCurrentTheme(context)
        val pad = dpToPx(context, 16f).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = ZkGlassDrawable.createGlassSurface(
                context = context,
                theme = currentTheme,
                cornerRadiusDp = 24f,
                fillColor = Color.argb(235, 16, 16, 24),
                strokeColor = currentTheme.glassStroke
            )
        }

        val title = TextView(context).apply {
            text = "ZK_CORP  •  THEME STUDIO"
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dpToPx(context, 12f).toInt())
        }
        root.addView(title)

        val listContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        for (theme in ZkThemeEngine.themes) {
            val isSelected = theme.id == currentTheme.id
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val cardPad = dpToPx(context, 14f).toInt()
                setPadding(cardPad, cardPad, cardPad, cardPad)
                background = ZkGlassDrawable.createGlassSurface(
                    context = context,
                    theme = theme,
                    cornerRadiusDp = theme.cornerRadiusDp,
                    fillColor = if (isSelected) {
                        Color.argb(
                            120,
                            Color.red(theme.primaryAccent),
                            Color.green(theme.primaryAccent),
                            Color.blue(theme.primaryAccent)
                        )
                    } else {
                        theme.glassFill
                    },
                    strokeColor = if (isSelected) theme.primaryAccent else theme.glassStroke
                )
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dpToPx(context, 10f).toInt()
                }
                layoutParams = lp
                setOnClickListener {
                    ZkThemeEngine.setCurrentTheme(context, theme.id)
                    onThemeSelected(theme)
                    dismiss()
                }
            }

            // Color orb preview
            val orbSize = dpToPx(context, 36f).toInt()
            val orb = TextView(context).apply {
                layoutParams = LinearLayout.LayoutParams(orbSize, orbSize).apply {
                    marginEnd = dpToPx(context, 14f).toInt()
                }
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(theme.primaryAccent, theme.secondaryAccent)
                ).apply {
                    shape = GradientDrawable.OVAL
                }
                gravity = Gravity.CENTER
                text = if (isSelected) "✓" else ""
                setTextColor(Color.WHITE)
            }
            card.addView(orb)

            val textCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            textCol.addView(
                TextView(context).apply {
                    text = theme.title
                    textSize = 15f
                    setTextColor(Color.WHITE)
                }
            )
            textCol.addView(
                TextView(context).apply {
                    text = "${theme.subtitle}  •  ${theme.tabLayoutMode.name.lowercase().replace('_', ' ')}"
                    textSize = 12f
                    setTextColor(Color.argb(190, 220, 220, 235))
                }
            )
            card.addView(textCol)
            listContainer.addView(card)
        }

        val scroll = ScrollView(context).apply {
            addView(listContainer)
        }
        root.addView(scroll)

        setContentView(root)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.90).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
}
