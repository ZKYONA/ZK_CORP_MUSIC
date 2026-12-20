package org.schabi.newpipe.ui.theme

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import org.schabi.newpipe.R
import org.schabi.newpipe.player.Player
import org.schabi.newpipe.player.ZkAudioBooster
import org.schabi.newpipe.ui.theme.ZkGlassDrawable.dpToPx
import org.schabi.newpipe.util.NavigationHelper

/**
 * Full-screen Apple Music style Now Playing screen connected to Player & ZkAudioBooster.
 */
class ZkAppleMusicPlayerDialog(
    context: Context,
    private val player: Player?
) : Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen) {

    private val handler = Handler(Looper.getMainLooper())
    private var titleView: TextView? = null
    private var artistView: TextView? = null
    private var artView: ImageView? = null
    private var playPauseBtn: ImageView? = null
    private var progressBar: SeekBar? = null
    private var timeCurrentView: TextView? = null
    private var timeTotalView: TextView? = null
    private var seeking = false

    private val updateRunnable = object : Runnable {
        override fun run() {
            syncWithPlayer()
            handler.postDelayed(this, 500L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)

        val pad = dpToPx(context, 24f).toInt()
        val scroll = ScrollView(context).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(pad, dpToPx(context, 36f).toInt(), pad, pad)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(61, 30, 51), Color.rgb(23, 18, 29), Color.BLACK)
            )
        }

        // Top dismiss pill
        val dismissBtn = TextView(context).apply {
            text = "⌄  Reproduciendo ahora"
            textSize = 14f
            setTextColor(Color.argb(200, 220, 220, 230))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(context, 20f).toInt())
            setOnClickListener { dismiss() }
        }
        root.addView(dismissBtn)

        // Large centered rounded artwork (Apple Music style)
        val artSize = minOf(
            dpToPx(context, 280f).toInt(),
            context.resources.displayMetrics.widthPixels - 2 * pad
        )
        artView = ImageView(context).apply {
            layoutParams = LinearLayout.LayoutParams(artSize, artSize).apply {
                bottomMargin = dpToPx(context, 28f).toInt()
            }
            scaleType = ImageView.ScaleType.CENTER_CROP
            elevation = dpToPx(context, 18f)
            clipToOutline = true
        }
        root.addView(artView)

        // Title & Artist
        titleView = TextView(context).apply {
            text = "ZK_CORP MUSIC"
            textSize = 22f
            setTextColor(Color.WHITE)
            maxLines = 1
            gravity = Gravity.START
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        root.addView(titleView)

        artistView = TextView(context).apply {
            text = "Selecciona una canción"
            textSize = 16f
            setTextColor(Color.parseColor("#FA243C"))
            maxLines = 1
            gravity = Gravity.START
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dpToPx(context, 20f).toInt()
            }
        }
        root.addView(artistView)

        // SeekBar
        progressBar = SeekBar(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        timeCurrentView?.text = formatTime(progress.toLong())
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {
                    seeking = true
                }
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    sb?.let { getPlayer()?.seekTo(it.progress.toLong()) }
                    seeking = false
                }
            })
        }
        root.addView(progressBar)

        // Time row
        val timeRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dpToPx(context, 24f).toInt()
            }
        }
        timeCurrentView = TextView(context).apply {
            text = "0:00"
            textSize = 12f
            setTextColor(Color.argb(170, 255, 255, 255))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        timeTotalView = TextView(context).apply {
            text = "0:00"
            textSize = 12f
            gravity = Gravity.END
            setTextColor(Color.argb(170, 255, 255, 255))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        timeRow.addView(timeCurrentView)
        timeRow.addView(timeTotalView)
        root.addView(timeRow)

        // Transport controls with a visible shuffle state.
        val controlsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dpToPx(context, 28f).toInt()
            }
        }
        fun control(resId: Int, description: String, size: Float): ImageView = ImageView(context).apply {
            setImageResource(resId)
            setColorFilter(Color.WHITE)
            contentDescription = description
            val pixels = dpToPx(context, size).toInt()
            layoutParams = LinearLayout.LayoutParams(pixels, pixels)
            setPadding(8, 8, 8, 8)
            isClickable = true
            isFocusable = true
        }
        val shuffleBtn = control(R.drawable.ic_shuffle, "Activar reproducción aleatoria", 46f)
        fun refreshShuffle() {
            val enabled = getPlayer()?.exoPlayer?.shuffleModeEnabled == true
            shuffleBtn.setColorFilter(if (enabled) Color.parseColor("#FA243C") else Color.WHITE)
            shuffleBtn.contentDescription = if (enabled) {
                "Desactivar reproducción aleatoria"
            } else {
                "Activar reproducción aleatoria"
            }
        }
        shuffleBtn.setOnClickListener {
            getPlayer()?.toggleShuffleModeEnabled()
            refreshShuffle()
        }
        refreshShuffle()
        val prevBtn = control(R.drawable.ic_previous, "Canción anterior", 50f).apply {
            setOnClickListener { getPlayer()?.playPrevious() }
        }
        playPauseBtn = control(R.drawable.ic_play_arrow, "Reproducir", 64f).apply {
            setOnClickListener {
                val p = getPlayer() ?: return@setOnClickListener
                if (p.isPlaying) p.pause() else p.play()
                syncWithPlayer()
            }
        }
        val nextBtn = control(R.drawable.ic_next, "Canción siguiente", 50f).apply {
            setOnClickListener { getPlayer()?.playNext() }
        }
        val repeatBtn = control(R.drawable.ic_repeat, "Cambiar repetición", 46f)
        fun refreshRepeat() {
            val mode = getPlayer()?.repeatMode ?: 0
            repeatBtn.setColorFilter(if (mode != 0) Color.parseColor("#FA243C") else Color.WHITE)
            repeatBtn.contentDescription = when (mode) {
                1 -> "Repetir una canción"
                2 -> "Repetir toda la cola"
                else -> "Repetición desactivada"
            }
        }
        repeatBtn.setOnClickListener {
            getPlayer()?.cycleNextRepeatMode()
            refreshRepeat()
        }
        refreshRepeat()
        controlsRow.addView(shuffleBtn)
        controlsRow.addView(prevBtn)
        controlsRow.addView(playPauseBtn)
        controlsRow.addView(nextBtn)
        controlsRow.addView(repeatBtn)
        root.addView(controlsRow)

        root.addView(
            TextView(context).apply {
                text = "A continuación   ›"
                textSize = 16f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER_VERTICAL
                setPadding(
                    dpToPx(context, 16f).toInt(),
                    dpToPx(context, 14f).toInt(),
                    dpToPx(context, 16f).toInt(),
                    dpToPx(context, 14f).toInt()
                )
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#413240"))
                    cornerRadius = dpToPx(context, 14f)
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dpToPx(context, 22f).toInt() }
                setOnClickListener {
                    dismiss()
                    NavigationHelper.openPlayQueue(context)
                }
            }
        )

        // Volume Boost Slider (100% - 200%)
        val boostLabel = TextView(context).apply {
            text = "Volumen Boost: ${ZkAudioBooster.currentVolumePercent}%"
            textSize = 13f
            setTextColor(Color.argb(210, 255, 255, 255))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        root.addView(boostLabel)

        val boostBar = SeekBar(context).apply {
            max = 100
            progress = (ZkAudioBooster.currentVolumePercent - 100).coerceIn(0, 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    val pct = 100 + progress
                    boostLabel.text = "Volumen Boost: $pct%"
                    if (fromUser) {
                        val sessionId = getPlayer()?.exoPlayer?.audioSessionId ?: -1
                        ZkAudioBooster.applyBoost(sessionId, pct)
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        root.addView(boostBar)

        scroll.addView(root)
        setContentView(scroll)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    }

    override fun onStart() {
        super.onStart()
        handler.post(updateRunnable)
    }

    override fun onStop() {
        handler.removeCallbacks(updateRunnable)
        super.onStop()
    }

    private fun getPlayer(): Player? = player

    private fun syncWithPlayer() {
        val p = getPlayer() ?: return
        titleView?.text = p.videoTitle
        artistView?.text = p.uploaderName
        playPauseBtn?.setImageResource(if (p.isPlaying) R.drawable.ic_pause else R.drawable.ic_play_arrow)
        playPauseBtn?.contentDescription = if (p.isPlaying) "Pausar" else "Reproducir"

        val exo = p.exoPlayer
        if (exo != null) {
            val dur = exo.duration.coerceAtLeast(0L).toInt()
            val pos = exo.currentPosition.coerceAtLeast(0L).toInt()
            progressBar?.max = dur
            if (!seeking) {
                progressBar?.progress = pos
                timeCurrentView?.text = formatTime(pos.toLong())
            }
            timeTotalView?.text = formatTime(dur.toLong())
        }
        val thumb = p.thumbnail
        if (thumb != null) {
            artView?.setImageBitmap(thumb)
        } else {
            artView?.setImageDrawable(null)
        }
    }

    private fun formatTime(ms: Long): String {
        val totalSec = (ms / 1000).coerceAtLeast(0L)
        val min = totalSec / 60
        val sec = totalSec % 60
        return String.format("%d:%02d", min, sec)
    }
}
