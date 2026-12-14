package org.schabi.newpipe.ui.theme

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import org.schabi.newpipe.player.ZkAudioBooster
import org.schabi.newpipe.ui.theme.ZkGlassDrawable.dpToPx

/**
 * Custom ZK_CORP MUSIC settings dialog:
 * - Pause/Resume animated temple GIF backdrop
 * - Volume Boost (100% - 200%)
 */
class ZkSettingsDialog(
    context: Context,
    private val backdropView: ZkCinematicBackdropView?
) : Dialog(context) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)

        val pad = dpToPx(context, 20f).toInt()
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            setBackgroundColor(Color.argb(242, 16, 16, 22))
        }

        val title = TextView(context).apply {
            text = "Configuración ZK_CORP MUSIC"
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dpToPx(context, 16f).toInt())
        }
        root.addView(title)

        // 1. Pause/Resume animated background
        val bgRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dpToPx(context, 16f).toInt())
        }
        val bgLabel = TextView(context).apply {
            text = "Pausar fondo animado"
            textSize = 15f
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val bgSwitch = Switch(context).apply {
            isChecked = backdropView?.isMotionPaused ?: false
            setOnCheckedChangeListener { _, _ ->
                backdropView?.toggleMotion()
            }
        }
        bgRow.addView(bgLabel)
        bgRow.addView(bgSwitch)
        root.addView(bgRow)

        // 1b. Colo-Colo Theme Switch
        val ccRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dpToPx(context, 16f).toInt())
        }
        val ccLabel = TextView(context).apply {
            text = "Tema Colo-Colo (Albo)"
            textSize = 15f
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val ccSwitch = Switch(context).apply {
            isChecked = backdropView?.isColoColoMode ?: false
            setOnCheckedChangeListener { _, isChecked ->
                backdropView?.setColoColoMode(isChecked)
            }
        }
        ccRow.addView(ccLabel)
        ccRow.addView(ccSwitch)
        root.addView(ccRow)

        // 2. Volume Boost (100% - 200%)
        val boostLabel = TextView(context).apply {
            text = "Volumen Boost: ${ZkAudioBooster.currentVolumePercent}%"
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dpToPx(context, 8f).toInt())
        }
        root.addView(boostLabel)

        val boostBar = SeekBar(context).apply {
            max = 100
            progress = (ZkAudioBooster.currentVolumePercent - 100).coerceIn(0, 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    val pct = 100 + progress
                    boostLabel.text = "Volumen Boost: $pct%"
                    ZkAudioBooster.applyBoost(-1, pct)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        root.addView(boostBar)

        // 3. Advanced Settings button
        val advBtn = TextView(context).apply {
            text = "Abrir Ajustes avanzados ›"
            textSize = 15f
            setTextColor(Color.parseColor("#FA243C"))
            setPadding(0, dpToPx(context, 18f).toInt(), 0, dpToPx(context, 4f).toInt())
            setOnClickListener {
                dismiss()
                org.schabi.newpipe.util.NavigationHelper.openSettings(context)
            }
        }
        root.addView(advBtn)

        setContentView(root)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.88).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
}
