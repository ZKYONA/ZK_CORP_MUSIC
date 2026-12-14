package org.schabi.newpipe.ui.theme

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.ViewGroup
import android.widget.RelativeLayout
import android.widget.TextView
import org.schabi.newpipe.ui.theme.ZkGlassDrawable.dpToPx
import org.schabi.newpipe.views.ScrollableTabLayout

/**
 * Applies the active ZkTheme's independent layout distribution,
 * Liquid Glass surfaces, and 3D depth styling to MainFragment.
 */
object ZkMainLayoutController {

    @JvmStatic
    fun applyThemeLayout(
        context: Context,
        headerView: TextView,
        themeButton: TextView,
        tabLayout: ScrollableTabLayout,
        pager: ViewGroup,
        onThemeChanged: () -> Unit
    ) {
        val theme = ZkThemeEngine.getCurrentTheme(context)

        // 1. Style Header
        headerView.text = theme.badgeText
        headerView.setTextColor(theme.textPrimary)
        headerView.background = ZkGlassDrawable.createHeaderGradient(context, theme)
        headerView.elevation = dpToPx(context, theme.cardElevationDp)
        val headerLp = headerView.layoutParams as RelativeLayout.LayoutParams
        headerLp.height = dpToPx(context, theme.headerHeightDp.toFloat()).toInt()
        val hMargin = dpToPx(context, 10f).toInt()
        headerLp.setMargins(hMargin, dpToPx(context, 6f).toInt(), hMargin, 0)
        headerView.layoutParams = headerLp

        // 2. Style Theme Studio Trigger Button
        themeButton.setTextColor(theme.textPrimary)
        themeButton.background = ZkGlassDrawable.createGlassSurface(
            context = context,
            theme = theme,
            cornerRadiusDp = 16f,
            fillColor = Color.argb(
                90,
                Color.red(theme.primaryAccent),
                Color.green(theme.primaryAccent),
                Color.blue(theme.primaryAccent)
            ),
            strokeColor = theme.glassStroke
        )
        themeButton.setOnClickListener {
            ZkThemeSelectorDialog(context) {
                applyThemeLayout(context, headerView, themeButton, tabLayout, pager, onThemeChanged)
                onThemeChanged()
            }.show()
        }

        // 3. Style TabLayout (Liquid Glass + 3D depth)
        tabLayout.background = ZkGlassDrawable.createGlassSurface(context, theme)
        tabLayout.elevation = dpToPx(context, theme.cardElevationDp)
        tabLayout.setSelectedTabIndicatorColor(theme.primaryAccent)
        tabLayout.setTabTextColors(theme.textSecondary, theme.textPrimary)
        tabLayout.tabIconTint = ColorStateList.valueOf(theme.textPrimary)

        // 4. Independent Layout Distribution per Theme
        val tabLp = RelativeLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        val pagerLp = RelativeLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )

        when (theme.tabLayoutMode) {
            ZkThemeEngine.TabLayoutMode.BOTTOM_FLOATING_PILL -> {
                tabLp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
                val mx = dpToPx(context, 18f).toInt()
                val mb = dpToPx(context, 14f).toInt()
                tabLp.setMargins(mx, 0, mx, mb)

                pagerLp.addRule(RelativeLayout.BELOW, headerView.id)
                pagerLp.addRule(RelativeLayout.ABOVE, tabLayout.id)
                pagerLp.setMargins(
                    dpToPx(context, 8f).toInt(),
                    dpToPx(context, 8f).toInt(),
                    dpToPx(context, 8f).toInt(),
                    dpToPx(context, 8f).toInt()
                )
            }

            ZkThemeEngine.TabLayoutMode.TOP_ARCANE_RAIL -> {
                tabLp.addRule(RelativeLayout.BELOW, headerView.id)
                val mx = dpToPx(context, 10f).toInt()
                val mt = dpToPx(context, 8f).toInt()
                tabLp.setMargins(mx, mt, mx, 0)

                pagerLp.addRule(RelativeLayout.BELOW, tabLayout.id)
                pagerLp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
                pagerLp.setMargins(
                    dpToPx(context, 8f).toInt(),
                    dpToPx(context, 8f).toInt(),
                    dpToPx(context, 8f).toInt(),
                    dpToPx(context, 8f).toInt()
                )
            }

            ZkThemeEngine.TabLayoutMode.BOTTOM_FULL_DOCK -> {
                tabLp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
                tabLp.setMargins(0, 0, 0, 0)

                pagerLp.addRule(RelativeLayout.BELOW, headerView.id)
                pagerLp.addRule(RelativeLayout.ABOVE, tabLayout.id)
                pagerLp.setMargins(
                    dpToPx(context, 6f).toInt(),
                    dpToPx(context, 6f).toInt(),
                    dpToPx(context, 6f).toInt(),
                    dpToPx(context, 6f).toInt()
                )
            }

            ZkThemeEngine.TabLayoutMode.BOTTOM_NEON_HUD -> {
                tabLp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
                val mx = dpToPx(context, 12f).toInt()
                val mb = dpToPx(context, 10f).toInt()
                tabLp.setMargins(mx, 0, mx, mb)

                pagerLp.addRule(RelativeLayout.BELOW, headerView.id)
                pagerLp.addRule(RelativeLayout.ABOVE, tabLayout.id)
                pagerLp.setMargins(
                    dpToPx(context, 10f).toInt(),
                    dpToPx(context, 8f).toInt(),
                    dpToPx(context, 10f).toInt(),
                    dpToPx(context, 8f).toInt()
                )
            }

            ZkThemeEngine.TabLayoutMode.TOP_CEL_STRIP -> {
                tabLp.addRule(RelativeLayout.BELOW, headerView.id)
                val mx = dpToPx(context, 18f).toInt()
                val mt = dpToPx(context, 10f).toInt()
                tabLp.setMargins(mx, mt, mx, 0)

                pagerLp.addRule(RelativeLayout.BELOW, tabLayout.id)
                pagerLp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
                pagerLp.setMargins(
                    dpToPx(context, 10f).toInt(),
                    dpToPx(context, 10f).toInt(),
                    dpToPx(context, 10f).toInt(),
                    dpToPx(context, 8f).toInt()
                )
            }

            ZkThemeEngine.TabLayoutMode.BOTTOM_CENTER_ORB -> {
                tabLp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM)
                val mx = dpToPx(context, 36f).toInt()
                val mb = dpToPx(context, 18f).toInt()
                tabLp.setMargins(mx, 0, mx, mb)

                pagerLp.addRule(RelativeLayout.BELOW, headerView.id)
                pagerLp.addRule(RelativeLayout.ABOVE, tabLayout.id)
                pagerLp.setMargins(
                    dpToPx(context, 8f).toInt(),
                    dpToPx(context, 8f).toInt(),
                    dpToPx(context, 8f).toInt(),
                    dpToPx(context, 8f).toInt()
                )
            }
        }

        tabLayout.layoutParams = tabLp
        pager.layoutParams = pagerLp
    }
}
