package org.schabi.newpipe.ui.theme

import android.content.Context
import android.graphics.Color
import androidx.annotation.ColorInt
import androidx.preference.PreferenceManager

/**
 * Defines the 6 independent visual themes & layout distributions for ZK_CORP MUSIC.
 */
object ZkThemeEngine {

    private const val PREF_KEY_THEME = "zk_corp_selected_theme_id"

    enum class TabLayoutMode {
        BOTTOM_FLOATING_PILL, // Apple Music Liquid Glass: floating rounded pill at bottom
        TOP_ARCANE_RAIL, // Black Clover: docked below grimoire header with ornate glow
        BOTTOM_FULL_DOCK, // Sakura Anime: full-width curved glass dock at bottom
        BOTTOM_NEON_HUD, // Cyberpunk Neo-Tokyo: angular neon-bordered bottom HUD
        TOP_CEL_STRIP, // Aetherial Cel-Shade: crisp pill strip under split header
        BOTTOM_CENTER_ORB // Obsidian 3D: compact centered floating pill dock
    }

    enum class BackdropStyle {
        LIQUID_AURORA,
        GRIMOIRE_MANA,
        SAKURA_PETALS,
        CYBER_GRID,
        CEL_CLOUDS,
        OBSIDIAN_DEPTH
    }

    data class ZkTheme(
        val id: String,
        val title: String,
        val subtitle: String,
        val badgeText: String,
        @ColorInt val bgStart: Int,
        @ColorInt val bgMid: Int,
        @ColorInt val bgEnd: Int,
        @ColorInt val primaryAccent: Int,
        @ColorInt val secondaryAccent: Int,
        @ColorInt val glassFill: Int,
        @ColorInt val glassStroke: Int,
        @ColorInt val textPrimary: Int,
        @ColorInt val textSecondary: Int,
        val tabLayoutMode: TabLayoutMode,
        val backdropStyle: BackdropStyle,
        val cornerRadiusDp: Float,
        val headerHeightDp: Int,
        val cardElevationDp: Float
    )

    val themes: List<ZkTheme> = listOf(
        ZkTheme(
            id = "black_clover",
            title = "Black Clover",
            subtitle = "Tema Principal • Apple Music",
            badgeText = "♣ ZK_CORP MUSIC",
            bgStart = Color.parseColor("#08080C"),
            bgMid = Color.parseColor("#1C0A10"),
            bgEnd = Color.parseColor("#07070A"),
            primaryAccent = Color.parseColor("#D91E36"),
            secondaryAccent = Color.parseColor("#F5B841"),
            glassFill = Color.parseColor("#38181216"),
            glassStroke = Color.parseColor("#66D91E36"),
            textPrimary = Color.parseColor("#FFFFFF"),
            textSecondary = Color.parseColor("#C4B8BC"),
            tabLayoutMode = TabLayoutMode.BOTTOM_FLOATING_PILL,
            backdropStyle = BackdropStyle.GRIMOIRE_MANA,
            cornerRadiusDp = 22f,
            headerHeightDp = 76,
            cardElevationDp = 14f
        ),
        ZkTheme(
            id = "apple_glass",
            title = "Apple Liquid Glass",
            subtitle = "Frosted depth • Crimson glow",
            badgeText = "ZK MUSIC  •  LIQUID",
            bgStart = Color.parseColor("#0B0B12"),
            bgMid = Color.parseColor("#180C18"),
            bgEnd = Color.parseColor("#08080D"),
            primaryAccent = Color.parseColor("#FA243C"),
            secondaryAccent = Color.parseColor("#FF6B81"),
            glassFill = Color.parseColor("#2AFFFFFF"),
            glassStroke = Color.parseColor("#4DFFFFFF"),
            textPrimary = Color.parseColor("#FFFFFF"),
            textSecondary = Color.parseColor("#B8B8C7"),
            tabLayoutMode = TabLayoutMode.BOTTOM_FLOATING_PILL,
            backdropStyle = BackdropStyle.LIQUID_AURORA,
            cornerRadiusDp = 24f,
            headerHeightDp = 72,
            cardElevationDp = 12f
        ),
        ZkTheme(
            id = "sakura_anime",
            title = "Sakura Anime Dusk",
            subtitle = "Twilight petals • Halftone",
            badgeText = "ZK MUSIC  •  桜",
            bgStart = Color.parseColor("#140D1E"),
            bgMid = Color.parseColor("#2A1530"),
            bgEnd = Color.parseColor("#100A18"),
            primaryAccent = Color.parseColor("#FF6B9E"),
            secondaryAccent = Color.parseColor("#FF9E7D"),
            glassFill = Color.parseColor("#2E281632"),
            glassStroke = Color.parseColor("#66FF8FB8"),
            textPrimary = Color.parseColor("#FFF5FA"),
            textSecondary = Color.parseColor("#D6BDD0"),
            tabLayoutMode = TabLayoutMode.BOTTOM_FULL_DOCK,
            backdropStyle = BackdropStyle.SAKURA_PETALS,
            cornerRadiusDp = 20f,
            headerHeightDp = 76,
            cardElevationDp = 10f
        ),
        ZkTheme(
            id = "neo_tokyo",
            title = "Neo-Tokyo Cyber",
            subtitle = "Electric HUD • Scanlines",
            badgeText = "ZK//NEO-TOKYO",
            bgStart = Color.parseColor("#050A18"),
            bgMid = Color.parseColor("#0B1633"),
            bgEnd = Color.parseColor("#040712"),
            primaryAccent = Color.parseColor("#00F0FF"),
            secondaryAccent = Color.parseColor("#FF007F"),
            glassFill = Color.parseColor("#2B0A1A36"),
            glassStroke = Color.parseColor("#8000F0FF"),
            textPrimary = Color.parseColor("#E6FCFF"),
            textSecondary = Color.parseColor("#8AB4D6"),
            tabLayoutMode = TabLayoutMode.BOTTOM_NEON_HUD,
            backdropStyle = BackdropStyle.CYBER_GRID,
            cornerRadiusDp = 8f,
            headerHeightDp = 68,
            cardElevationDp = 14f
        ),
        ZkTheme(
            id = "cel_aether",
            title = "Aetherial Cel-Shade",
            subtitle = "Crisp anime • Sky & Gold",
            badgeText = "AETHER  •  ZK",
            bgStart = Color.parseColor("#0E1326"),
            bgMid = Color.parseColor("#182848"),
            bgEnd = Color.parseColor("#0B1020"),
            primaryAccent = Color.parseColor("#38BDF8"),
            secondaryAccent = Color.parseColor("#FACC15"),
            glassFill = Color.parseColor("#3313203E"),
            glassStroke = Color.parseColor("#9938BDF8"),
            textPrimary = Color.parseColor("#F8FAFC"),
            textSecondary = Color.parseColor("#94A3B8"),
            tabLayoutMode = TabLayoutMode.TOP_CEL_STRIP,
            backdropStyle = BackdropStyle.CEL_CLOUDS,
            cornerRadiusDp = 16f,
            headerHeightDp = 74,
            cardElevationDp = 12f
        ),
        ZkTheme(
            id = "obsidian_3d",
            title = "Obsidian Minimal 3D",
            subtitle = "Platinum rim • Deep 3D",
            badgeText = "ZK  •  OBSIDIAN",
            bgStart = Color.parseColor("#050507"),
            bgMid = Color.parseColor("#11131A"),
            bgEnd = Color.parseColor("#040406"),
            primaryAccent = Color.parseColor("#60A5FA"),
            secondaryAccent = Color.parseColor("#E2E8F0"),
            glassFill = Color.parseColor("#24FFFFFF"),
            glassStroke = Color.parseColor("#40E2E8F0"),
            textPrimary = Color.parseColor("#F1F5F9"),
            textSecondary = Color.parseColor("#94A3B8"),
            tabLayoutMode = TabLayoutMode.BOTTOM_CENTER_ORB,
            backdropStyle = BackdropStyle.OBSIDIAN_DEPTH,
            cornerRadiusDp = 28f,
            headerHeightDp = 64,
            cardElevationDp = 18f
        )
    )

    fun getCurrentTheme(context: Context): ZkTheme {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val id = prefs.getString(PREF_KEY_THEME, themes.first().id)
        return themes.firstOrNull { it.id == id } ?: themes.first()
    }

    fun setCurrentTheme(context: Context, themeId: String) {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .putString(PREF_KEY_THEME, themeId)
            .apply()
    }
}
