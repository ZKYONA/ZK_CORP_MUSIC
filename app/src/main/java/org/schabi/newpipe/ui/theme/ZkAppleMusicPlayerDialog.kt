package org.schabi.newpipe.ui.theme

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import org.schabi.newpipe.player.Player
import org.schabi.newpipe.player.ZkAudioBooster
import org.schabi.newpipe.ui.theme.ZkGlassDrawable.dpToPx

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
    private var playPauseBtn: TextView? = null
    private var progressBar: SeekBar? = null
    private var timeCurrentView: TextView? = null
    private var timeTotalView: TextView? = null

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
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(pad, dpToPx(context, 36f).toInt(), pad, pad)
            setBackgroundColor(Color.argb(235, 10, 10, 14))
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
        val artSize = dpToPx(context, 280f).toInt()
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
                        getPlayer()?.seekTo(progress.toLong())
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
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
        val prevBtn = TextView(context).apply {
            text = "⏮"
            textSize = 30f
            setTextColor(Color.WHITE)
            setPadding(40, 20, 40, 20)
            setOnClickListener { getPlayer()?.playPrevious() }
        }
        playPauseBtn = TextView(context).apply {
            text = "▶"
            textSize = 42f
            setTextColor(Color.WHITE)
            setPadding(56, 20, 56, 20)
            setOnClickListener {
                val p = getPlayer() ?: return@setOnClickListener
                if (p.isPlaying) p.pause() else p.play()
                syncWithPlayer()
            }
        }
        val nextBtn = TextView(context).apply {
            text = "⏭"
            textSize = 30f
            setTextColor(Color.WHITE)
            setPadding(40, 20, 40, 20)
            setOnClickListener { getPlayer()?.playNext() }
        }
        val shuffleBtn = TextView(context).apply {
            text = "🔀"
            textSize = 25f
            setPadding(24, 20, 24, 20)
            contentDescription = "Activar reproducción aleatoria"
            fun refresh() {
                val enabled = getPlayer()?.exoPlayer?.shuffleModeEnabled == true
                setTextColor(if (enabled) Color.parseColor("#FA243C") else Color.WHITE)
                contentDescription = if (enabled) {
                    "Desactivar reproducción aleatoria"
                } else {
                    "Activar reproducción aleatoria"
                }
            }
            setOnClickListener {
                getPlayer()?.toggleShuffleModeEnabled()
                refresh()
            }
            refresh()
        }
        controlsRow.addView(prevBtn)
        controlsRow.addView(playPauseBtn)
        controlsRow.addView(nextBtn)
        controlsRow.addView(shuffleBtn)
        root.addView(controlsRow)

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
                    val sessionId = getPlayer()?.exoPlayer?.audioSessionId ?: -1
                    ZkAudioBooster.applyBoost(sessionId, pct)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        root.addView(boostBar)

        setContentView(root)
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
        titleView?.text = p.videoTitle ?: "ZK_CORP MUSIC"
        artistView?.text = p.uploaderName ?: ""
        playPauseBtn?.text = if (p.isPlaying) "⏸" else "▶"

        val exo = p.exoPlayer
        if (exo != null) {
            val dur = exo.duration.coerceAtLeast(0L).toInt()
            val pos = exo.currentPosition.coerceAtLeast(0L).toInt()
            progressBar?.max = dur
            progressBar?.progress = pos
            timeCurrentView?.text = formatTime(pos.toLong())
            timeTotalView?.text = formatTime(dur.toLong())
        }
        val thumb = p.thumbnail
        if (thumb != null) {
            artView?.setImageBitmap(thumb)
        }
    }

    private fun formatTime(ms: Long): String {
        val totalSec = (ms / 1000).coerceAtLeast(0L)
        val min = totalSec / 60
        val sec = totalSec % 60
        return String.format("%d:%02d", min, sec)
    }
}
