package org.schabi.newpipe.player;

import static org.schabi.newpipe.QueueItemMenuUtil.openPopupMenu;
import static org.schabi.newpipe.player.helper.PlayerHelper.formatSpeed;

import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.provider.Settings;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.exoplayer2.PlaybackParameters;

import org.schabi.newpipe.R;
import org.schabi.newpipe.databinding.ActivityPlayerQueueControlBinding;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.fragments.OnScrollBelowItemsListener;
import org.schabi.newpipe.local.dialog.PlaylistDialog;
import org.schabi.newpipe.player.event.PlayerEventListener;
import org.schabi.newpipe.player.helper.PlaybackParameterDialog;
import org.schabi.newpipe.player.mediaitem.MediaItemTag;
import org.schabi.newpipe.player.playqueue.PlayQueue;
import org.schabi.newpipe.player.playqueue.PlayQueueAdapter;
import org.schabi.newpipe.player.playqueue.PlayQueueItem;
import org.schabi.newpipe.player.playqueue.PlayQueueItemBuilder;
import org.schabi.newpipe.player.playqueue.PlayQueueItemHolder;
import org.schabi.newpipe.player.playqueue.PlayQueueItemTouchCallback;
import org.schabi.newpipe.util.Localization;
import org.schabi.newpipe.util.NavigationHelper;
import org.schabi.newpipe.util.PermissionHelper;
import org.schabi.newpipe.util.ServiceHelper;
import org.schabi.newpipe.util.ThemeHelper;

import java.util.List;
import java.util.Optional;

public final class PlayQueueActivity extends AppCompatActivity
        implements PlayerEventListener, SeekBar.OnSeekBarChangeListener,
        View.OnClickListener, PlaybackParameterDialog.Callback {

    private static final String TAG = PlayQueueActivity.class.getSimpleName();

    private static final int SMOOTH_SCROLL_MAXIMUM_DISTANCE = 80;

    private static final int MENU_ID_AUDIO_TRACK = 71;

    private Player player;

    private boolean serviceBound;
    private ServiceConnection serviceConnection;

    private boolean seeking;
    private String zkLastTrack;
    private int zkAppliedMode = -1;
    private boolean zkAppliedReduced;
    private android.media.audiofx.Visualizer zkVisualizer;
    private org.schabi.newpipe.views.ZkSpectrumView zkAudioMeter;
    private int zkVisualSession;
    private boolean zkForeground;
    private boolean zkPlaying;
    private long zkNextVisualAttempt;
    private boolean zkVisualEnabled() {
        return androidx.preference.PreferenceManager.getDefaultSharedPreferences(this)
                .getBoolean("zk_visualizer_enabled", false);
    }

    private void stopZkVisualizer() {
        if (zkVisualizer != null) {
            try { zkVisualizer.release(); } catch (RuntimeException ignored) { }
            zkVisualizer = null;
        }
        zkVisualSession = 0;
        if (zkAudioMeter != null) zkAudioMeter.setVisibility(View.GONE);
    }

    private void refreshZkVisualizer() {
        if (!zkVisualEnabled() || !zkForeground || !zkPlaying || zkAppliedReduced || player == null
                || androidx.core.content.ContextCompat.checkSelfPermission(this,
                android.Manifest.permission.RECORD_AUDIO)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            stopZkVisualizer();
            return;
        }
        final int session = player.getZkAudioSessionId();
        if (session <= 0) { stopZkVisualizer(); return; }
        if (zkVisualizer != null && zkVisualSession == session) return;
        if (android.os.SystemClock.elapsedRealtime() < zkNextVisualAttempt) return;
        stopZkVisualizer();
        zkNextVisualAttempt = android.os.SystemClock.elapsedRealtime() + 5000L;
        try {
            zkVisualizer = new android.media.audiofx.Visualizer(session);
            zkVisualizer.setCaptureSize(Math.min(1024, android.media.audiofx.Visualizer.getCaptureSizeRange()[1]));
            zkVisualizer.setDataCaptureListener(new android.media.audiofx.Visualizer.OnDataCaptureListener() {
                @Override public void onWaveFormDataCapture(android.media.audiofx.Visualizer v, byte[] data, int rate) { }
                @Override public void onFftDataCapture(android.media.audiofx.Visualizer v, byte[] data, int rate) {
                    if (data == null || data.length < 4) return;
                    final float[] levels = new float[32];
                    final int bins = data.length / 2;
                    for (int i = 0; i < levels.length; i++) {
                        int lo = Math.max(1, (int) Math.pow(bins, i / 32.0));
                        int hi = Math.min(bins, Math.max(lo + 1, (int) Math.pow(bins, (i + 1) / 32.0)));
                        double peak = 0;
                        for (int k = lo; k < hi; k++) {
                            peak = Math.max(peak, Math.hypot(data[2*k], data[2*k+1]));
                        }
                        levels[i] = (float) Math.min(1, Math.log1p(peak) / Math.log(128));
                    }
                    runOnUiThread(() -> {
                        if (zkVisualizer == v && zkForeground && zkAudioMeter != null) {
                            zkAudioMeter.updateSpectrum(levels);
                        }
                    });
                }
            }, android.media.audiofx.Visualizer.getMaxCaptureRate() / 2, false, true);
            zkVisualizer.setEnabled(true);
            zkVisualSession = session;
            zkAudioMeter.setVisibility(View.VISIBLE);
        } catch (RuntimeException e) { stopZkVisualizer(); }
    }
    private android.hardware.SensorManager zkSensors;
    private final android.hardware.SensorEventListener zkTilt = new android.hardware.SensorEventListener() {
        @Override public void onAccuracyChanged(android.hardware.Sensor sensor, int accuracy) { }
        @Override public void onSensorChanged(android.hardware.SensorEvent event) {
            if (queueControlBinding == null || zkAppliedReduced || event.values.length < 2) return;
            final View cover = queueControlBinding.zkCover;
            final float x = Math.max(-6f, Math.min(6f, event.values[0]));
            final float y = Math.max(-6f, Math.min(6f, event.values[1]));
            cover.setRotationY(cover.getRotationY() * .85f + x * .15f);
            cover.setRotationX(cover.getRotationX() * .85f - y * .15f);
            cover.setTranslationX(x * .65f);
        }
    };

    /**
     * The calculated max width for {@code R.id.queue_total_duration}
     * used to set a fixed width for the TextView to prevent {@code R.id.artist_name}
     * from resetting to left when updating the duration text.
     */
    private int queueDurationWidth;

    ////////////////////////////////////////////////////////////////////////////
    // Views
    ////////////////////////////////////////////////////////////////////////////

    private ActivityPlayerQueueControlBinding queueControlBinding;

    private ItemTouchHelper itemTouchHelper;

    private Menu menu;

    ////////////////////////////////////////////////////////////////////////////
    // Activity Lifecycle
    ////////////////////////////////////////////////////////////////////////////

    @Override
    protected void onCreate(final Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ThemeHelper.setTheme(this, ServiceHelper.getSelectedServiceId(this));

        queueControlBinding = ActivityPlayerQueueControlBinding.inflate(getLayoutInflater());
        setContentView(queueControlBinding.getRoot());
        zkAudioMeter = new org.schabi.newpipe.views.ZkSpectrumView(this);
        zkAudioMeter.setContentDescription("Nivel de audio");
        zkAudioMeter.setVisibility(View.GONE);
        ((android.widget.LinearLayout) queueControlBinding.metadata).addView(zkAudioMeter,
                new android.widget.LinearLayout.LayoutParams(-1, (int) (36 * getResources().getDisplayMetrics().density)));
        applyZkPlayerTheme();

        setSupportActionBar(queueControlBinding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.title_activity_play_queue);
        }

        serviceConnection = getServiceConnection();
        bind();
    }

    private void applyZkPlayerTheme() {
        final android.content.SharedPreferences prefs =
                androidx.preference.PreferenceManager.getDefaultSharedPreferences(this);
        final int mode = Math.max(0, Math.min(5, prefs.getInt("zk_visual_theme", 0)));
        final int[] accents = {0xfff28bae, 0xffff4267, 0xff56e4aa,
                0xff74c8ff, 0xffffcf65, 0xffbd9aff};
        final int[] surfaces = {0xff30203d, 0xff350e1b, 0xff10352d,
                0xff122d49, 0xff39270e, 0xff29174b};
        final int accent = accents[mode];
        if (zkAudioMeter != null) zkAudioMeter.setAccent(accent);
        final int surface = surfaces[mode];
        final boolean reduced = prefs.getBoolean("zk_reduce_effects", false);
        if (zkAppliedMode == mode && zkAppliedReduced == reduced) return;
        zkAppliedMode = mode;
        zkAppliedReduced = reduced;
        final android.content.res.ColorStateList tint =
                android.content.res.ColorStateList.valueOf(accent);
        final android.graphics.drawable.GradientDrawable glass =
                new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                        new int[]{surface, 0xff17121f, surface});
        glass.setCornerRadius(18 * getResources().getDisplayMetrics().density);
        glass.setStroke(1, accent);
        final String[] artNames = {"zk_sakura", "zk_antimagic", "zk_wind",
                "zk_water", "zk_stellar", "zk_crystal"};
        final int artId = getResources().getIdentifier(artNames[mode], "drawable", getPackageName());
        android.graphics.drawable.Drawable backdrop = glass;
        if (!reduced) {
            final android.graphics.drawable.Drawable art = artId == 0
                    ? new org.schabi.newpipe.views.ZkSceneDrawable(mode, surface, accent)
                    : androidx.core.content.ContextCompat.getDrawable(this, artId);
            final android.graphics.drawable.GradientDrawable veil =
                    new android.graphics.drawable.GradientDrawable(
                            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                            new int[]{0x55080711, 0x99080711, 0xee080711});
            backdrop = new android.graphics.drawable.LayerDrawable(
                    new android.graphics.drawable.Drawable[]{art, veil});
        }
        queueControlBinding.metadata.setBackground(backdrop);
        final android.graphics.drawable.GradientDrawable screenShade =
                new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{0xdd080711, 0xcc080711, 0xf5080711});
        if (!reduced && artId != 0) {
            queueControlBinding.getRoot().setBackground(
                    new android.graphics.drawable.LayerDrawable(
                            new android.graphics.drawable.Drawable[]{
                                androidx.core.content.ContextCompat.getDrawable(this, artId),
                                screenShade}));
        } else {
            queueControlBinding.getRoot().setBackgroundColor(0xff100d17);
        }
        queueControlBinding.playQueue.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        queueControlBinding.songName.setShadowLayer(3f, 0f, 1f, 0xff080711);
        queueControlBinding.artistName.setShadowLayer(2f, 0f, 1f, 0xff080711);
        final float density = getResources().getDisplayMetrics().density;
        final int available = getResources().getConfiguration().screenHeightDp;
        final int[] coverHeights = {180, 145, 155, 170, 185, 160};
        final android.view.ViewGroup.LayoutParams coverParams =
                queueControlBinding.zkCover.getLayoutParams();
        coverParams.height = (int) (Math.min(coverHeights[mode],
                Math.max(72, available / 4)) * density);
        coverParams.width = coverParams.height;
        if (coverParams instanceof android.widget.LinearLayout.LayoutParams) {
            ((android.widget.LinearLayout.LayoutParams) coverParams).gravity =
                    android.view.Gravity.CENTER_HORIZONTAL;
        }
        queueControlBinding.zkCover.setLayoutParams(coverParams);
        final android.graphics.drawable.GradientDrawable coverRim =
                new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                        new int[]{0xfff9eaff, accent, surface, accent});
        final float coverRadius = mode == 1 || mode == 5 ? 16 * density
                : coverParams.height / 2f;
        coverRim.setCornerRadius(coverRadius);
        queueControlBinding.zkCover.setBackground(coverRim);
        queueControlBinding.zkCover.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(android.view.View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), coverRadius);
            }
        });
        queueControlBinding.zkCover.setClipToOutline(true);
        queueControlBinding.zkCover.setElevation(reduced ? 0 : 8 * density);
        final int rimWidth = Math.max(2, (int) (3 * density));
        queueControlBinding.zkCover.setPadding(rimWidth, rimWidth, rimWidth, rimWidth);
        queueControlBinding.zkCover.setForeground(
                new org.schabi.newpipe.views.ZkArtworkFrame(mode, accent));
        queueControlBinding.zkCover.setScaleType(mode == 5
                ? android.widget.ImageView.ScaleType.FIT_CENTER
                : android.widget.ImageView.ScaleType.CENTER_CROP);
        queueControlBinding.songName.setGravity(mode == 0 || mode == 3 || mode == 4
                ? android.view.Gravity.CENTER : android.view.Gravity.START);
        queueControlBinding.songName.setTextSize(mode == 1 ? 24 : 20);
        final float radius = (mode == 1 || mode == 5 ? 12 : 50) * density;
        final android.graphics.drawable.GradientDrawable rim =
                new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                        new int[]{0xfff9eaff, accent, surface, accent});
        rim.setCornerRadius(radius);
        final android.graphics.drawable.GradientDrawable core =
                new android.graphics.drawable.GradientDrawable(
                        android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{androidx.core.graphics.ColorUtils.blendARGB(accent, 0xffffffff, .25f),
                                surface, 0xff100a19});
        core.setCornerRadius(radius);
        final android.graphics.drawable.LayerDrawable playShape =
                new android.graphics.drawable.LayerDrawable(
                        new android.graphics.drawable.Drawable[]{rim, core});
        final int inset = Math.max(1, (int) (2 * density));
        playShape.setLayerInset(1, inset, inset, inset, inset);
        queueControlBinding.controlPlayPause.setBackground(
                new android.graphics.drawable.RippleDrawable(
                        android.content.res.ColorStateList.valueOf(0x66ffffff), playShape, null));
        queueControlBinding.controlPlayPause.setElevation(reduced ? 0 : 6 * density);
        queueControlBinding.songName.setTextColor(0xffffffff);
        queueControlBinding.artistName.setTextColor(0xffeee7f2);
        queueControlBinding.seekBar.setProgressTintList(tint);
        queueControlBinding.seekBar.setThumbTintList(tint);
        queueControlBinding.currentTime.setTextColor(accent);
        queueControlBinding.endTime.setTextColor(accent);
        queueControlBinding.controlPlayPause.setImageTintList(android.content.res.ColorStateList.valueOf(0xffffffff));
        queueControlBinding.controlBackward.setImageTintList(tint);
        queueControlBinding.controlForward.setImageTintList(tint);
        queueControlBinding.controlFastForward.setImageTintList(tint);
        queueControlBinding.controlFastRewind.setImageTintList(tint);
        queueControlBinding.metadata.animate().cancel();
        queueControlBinding.metadata.setAlpha(1f);
        if (!reduced) {
            queueControlBinding.metadata.setAlpha(0.75f);
            queueControlBinding.metadata.animate().alpha(1f).setDuration(220).start();
        }
        queueControlBinding.toolbar.setBackgroundColor(surface);
        getWindow().setStatusBarColor(surface);
    }

    @Override
    protected void onResume() {
        super.onResume();
        zkForeground = true;
        zkNextVisualAttempt = 0;
        refreshZkVisualizer();
        if (queueControlBinding != null) applyZkPlayerTheme();
        zkSensors = (android.hardware.SensorManager) getSystemService(SENSOR_SERVICE);
        if (!zkAppliedReduced && zkSensors != null) {
            final android.hardware.Sensor sensor = zkSensors.getDefaultSensor(android.hardware.Sensor.TYPE_GRAVITY);
            if (sensor != null) zkSensors.registerListener(zkTilt, sensor, android.hardware.SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(final Menu m) {
        this.menu = m;
        m.add(0, 0x5a4b0002, 100, "Ecualizador");
        m.add(0, 0x5a4b0003, 101, "Visualizador de audio").setCheckable(true).setChecked(zkVisualEnabled());
        getMenuInflater().inflate(R.menu.menu_play_queue, m);
        getMenuInflater().inflate(R.menu.menu_play_queue_bg, m);
        buildAudioTrackMenu();
        onMaybeMuteChanged();
        // to avoid null reference
        if (player != null) {
            onPlaybackParameterChanged(player.getPlaybackParameters());
        }
        return true;
    }

    // Allow to setup visibility of menuItems
    @Override
    public boolean onPrepareOptionsMenu(final Menu m) {
        if (player != null) {
            menu.findItem(R.id.action_switch_popup)
                    .setVisible(!player.popupPlayerSelected());
            menu.findItem(R.id.action_switch_background)
                    .setVisible(!player.audioPlayerSelected());
        }
        return super.onPrepareOptionsMenu(m);
    }

    @Override
    public boolean onOptionsItemSelected(final MenuItem item) {
        final int itemId = item.getItemId();
        if (itemId == 0x5a4b0003) {
            final boolean enabled = !zkVisualEnabled();
            androidx.preference.PreferenceManager.getDefaultSharedPreferences(this).edit()
                    .putBoolean("zk_visualizer_enabled", enabled).apply();
            item.setChecked(enabled);
            if (!enabled) { stopZkVisualizer(); return true; }
            zkNextVisualAttempt = 0;
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECORD_AUDIO)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.RECORD_AUDIO}, 902);
            } else { refreshZkVisualizer(); }
            return true;
        }
        if (itemId == 0x5a4b0002) {
            openZkEqualizer();
            return true;
        } else if (itemId == android.R.id.home) {
            finish();
            return true;
        } else if (itemId == R.id.action_settings) {
            NavigationHelper.openSettings(this);
            return true;
        } else if (itemId == R.id.action_append_playlist) {
            PlaylistDialog.showForPlayQueue(player, getSupportFragmentManager());
            return true;
        } else if (itemId == R.id.action_playback_speed) {
            openPlaybackParameterDialog();
            return true;
        } else if (itemId == R.id.action_mute) {
            player.toggleMute();
            return true;
        } else if (itemId == R.id.action_system_audio) {
            startActivity(new Intent(Settings.ACTION_SOUND_SETTINGS));
            return true;
        } else if (itemId == R.id.action_switch_main) {
            this.player.setRecovery();
            NavigationHelper.playOnMainPlayer(this, player.getPlayQueue(), true);
            return true;
        } else if (itemId == R.id.action_switch_popup) {
            if (PermissionHelper.isPopupEnabledElseAsk(this)) {
                this.player.setRecovery();
                NavigationHelper.playOnPopupPlayer(this, player.getPlayQueue(), true);
            }
            return true;
        } else if (itemId == R.id.action_switch_background) {
            this.player.setRecovery();
            NavigationHelper.playOnBackgroundPlayer(this, player.getPlayQueue(), true);
            return true;
        }

        if (item.getGroupId() == MENU_ID_AUDIO_TRACK) {
            onAudioTrackClick(item.getItemId());
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void saveZkEqualizer(android.media.audiofx.Equalizer eq) {
        try {
            final android.content.SharedPreferences.Editor editor =
                    androidx.preference.PreferenceManager.getDefaultSharedPreferences(this).edit();
            editor.putBoolean("zk_eq_enabled", eq.getEnabled());
            for (short band = 0; band < eq.getNumberOfBands(); band++) {
                editor.putInt("zk_eq_" + eq.getCenterFreq(band), eq.getBandLevel(band));
            }
            editor.apply();
        } catch (RuntimeException ignored) { }
    }

    private void openZkEqualizer() {
        final android.media.audiofx.Equalizer eq = player == null ? null : player.getZkEqualizer();
        if (eq == null) {
            openZkSystemEqualizer();
            return;
        }
        try {
            final android.widget.LinearLayout panel = new android.widget.LinearLayout(this);
            panel.setOrientation(android.widget.LinearLayout.VERTICAL);
            final int pad = (int) (16 * getResources().getDisplayMetrics().density);
            panel.setPadding(pad, pad, pad, pad);
            final android.widget.Switch enabled = new android.widget.Switch(this);
            enabled.setText("Activar ecualizador");
            enabled.setChecked(eq.getEnabled());
            panel.addView(enabled);
            enabled.setOnCheckedChangeListener((button, checked) -> {
                try { eq.setEnabled(checked); saveZkEqualizer(eq); } catch (RuntimeException ignored) { }
            });
            final short[] range = eq.getBandLevelRange();
            final java.util.List<SeekBar> sliders = new java.util.ArrayList<>();
            final java.util.List<android.widget.TextView> labels = new java.util.ArrayList<>();
            for (short band = 0; band < eq.getNumberOfBands(); band++) {
                final short index = band;
                final android.widget.TextView label = new android.widget.TextView(this);
                final int hz = eq.getCenterFreq(index) / 1000;
                label.setText(hz + " Hz  •  " + (eq.getBandLevel(index) / 100f) + " dB");
                labels.add(label);
                panel.addView(label);
                final SeekBar slider = new SeekBar(this);
                slider.setMax(range[1] - range[0]);
                slider.setProgress(eq.getBandLevel(index) - range[0]);
                panel.addView(slider);
                sliders.add(slider);
                slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override public void onProgressChanged(SeekBar bar, int value, boolean user) {
                        if (user) {
                            try {
                                eq.setBandLevel(index, (short) (value + range[0]));
                                label.setText(hz + " Hz  •  " + ((value + range[0]) / 100f) + " dB");
                            } catch (RuntimeException ignored) { }
                        }
                    }
                    @Override public void onStartTrackingTouch(SeekBar bar) { }
                    @Override public void onStopTrackingTouch(SeekBar bar) { saveZkEqualizer(eq); }
                });
            }
            final android.widget.Button profiles = new android.widget.Button(this);
            profiles.setText("Perfiles musicales");
            panel.addView(profiles, 1);
            profiles.setOnClickListener(v -> {
                final String[] names = {"Plano", "Reggaetón", "Trap", "Anime",
                        "Graves", "Voces", "Rock"};
                final int[][] curves = {{0,0,0}, {5,0,2}, {6,-2,3}, {2,3,4},
                        {6,0,0}, {-2,4,2}, {4,-1,4}};
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("Perfil de sonido")
                        .setItems(names, (dialog, which) -> {
                            try {
                                for (short band = 0; band < eq.getNumberOfBands(); band++) {
                                    final int hz = eq.getCenterFreq(band) / 1000;
                                    final int group = hz < 250 ? 0 : hz < 4000 ? 1 : 2;
                                    final short gain = (short) Math.max(range[0],
                                            Math.min(range[1], curves[which][group] * 100));
                                    eq.setBandLevel(band, gain);
                                    sliders.get(band).setProgress(gain - range[0]);
                                    labels.get(band).setText(hz + " Hz  •  " + gain / 100f + " dB");
                                }
                                eq.setEnabled(true);
                                enabled.setChecked(eq.getEnabled());
                                saveZkEqualizer(eq);
                            } catch (RuntimeException e) {
                                android.widget.Toast.makeText(this, "Perfil no disponible",
                                        android.widget.Toast.LENGTH_SHORT).show();
                            }
                        }).show();
            });
            final android.widget.ScrollView scroll = new android.widget.ScrollView(this);
            scroll.addView(panel);
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("ZK Audio Studio").setView(scroll)
                    .setNeutralButton("Sistema", (dialog, which) -> openZkSystemEqualizer())
                    .setPositiveButton(android.R.string.ok, null).show();
        } catch (RuntimeException e) {
            openZkSystemEqualizer();
        }
    }

    private void openZkSystemEqualizer() {
        final int session = player == null ? 0 : player.getZkAudioSessionId();
        if (session <= 0) {
            android.widget.Toast.makeText(this, "Reproduce una canción primero",
                    android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        final Intent intent = new Intent(
                android.media.audiofx.AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL);
        intent.putExtra(android.media.audiofx.AudioEffect.EXTRA_AUDIO_SESSION, session);
        intent.putExtra(android.media.audiofx.AudioEffect.EXTRA_PACKAGE_NAME, getPackageName());
        intent.putExtra(android.media.audiofx.AudioEffect.EXTRA_CONTENT_TYPE,
                android.media.audiofx.AudioEffect.CONTENT_TYPE_MUSIC);
        try {
            startActivity(intent);
        } catch (android.content.ActivityNotFoundException e) {
            android.widget.Toast.makeText(this, "Ecualizador del sistema no disponible",
                    android.widget.Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onPause() {
        if (zkSensors != null) zkSensors.unregisterListener(zkTilt);
        if (queueControlBinding != null) {
            queueControlBinding.zkCover.setRotationX(0f);
            queueControlBinding.zkCover.setRotationY(0f);
            queueControlBinding.zkCover.setTranslationX(0f);
        }
        zkForeground = false;
        stopZkVisualizer();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unbind();
    }

    ////////////////////////////////////////////////////////////////////////////
    // Service Connection
    ////////////////////////////////////////////////////////////////////////////

    private void bind() {
        // Note: this code should not really exist, and PlayerHolder should be used instead, but
        // it will be rewritten when NewPlayer will replace the current player.
        final Intent bindIntent = new Intent(this, PlayerService.class);
        bindIntent.setAction(PlayerService.BIND_PLAYER_HOLDER_ACTION);
        final boolean success = bindService(bindIntent, serviceConnection, BIND_AUTO_CREATE);
        if (!success) {
            unbindService(serviceConnection);
        }
        serviceBound = success;
    }

    private void unbind() {
        if (serviceBound) {
            unbindService(serviceConnection);
            serviceBound = false;
            if (player != null) {
                player.removeActivityListener(this);
            }

            onQueueUpdate(null);
            if (itemTouchHelper != null) {
                itemTouchHelper.attachToRecyclerView(null);
            }

            itemTouchHelper = null;
            player = null;
        }
    }

    private ServiceConnection getServiceConnection() {
        return new ServiceConnection() {
            @Override
            public void onServiceDisconnected(final ComponentName name) {
                Log.d(TAG, "Player service is disconnected");
            }

            @Override
            public void onServiceConnected(final ComponentName name, final IBinder service) {
                Log.d(TAG, "Player service is connected");

                if (service instanceof PlayerService.LocalBinder) {
                    player = ((PlayerService.LocalBinder) service).getService().getPlayer();
                }

                if (player == null || player.getPlayQueue() == null || player.exoPlayerIsNull()) {
                    unbind();
                } else {
                    onQueueUpdate(player.getPlayQueue());
                    buildComponents();
                    if (player != null) {
                        player.setActivityListener(PlayQueueActivity.this);
                    }
                }
            }
        };
    }

    ////////////////////////////////////////////////////////////////////////////
    // Component Building
    ////////////////////////////////////////////////////////////////////////////

    private void buildComponents() {
        buildQueue();
        buildMetadata();
        buildSeekBar();
        buildControls();
    }

    private void buildQueue() {
        queueControlBinding.playQueue.setLayoutManager(new LinearLayoutManager(this));
        queueControlBinding.playQueue.setClickable(true);
        queueControlBinding.playQueue.setLongClickable(true);
        queueControlBinding.playQueue.clearOnScrollListeners();
        queueControlBinding.playQueue.addOnScrollListener(getQueueScrollListener());

        itemTouchHelper = new ItemTouchHelper(getItemTouchCallback());
        itemTouchHelper.attachToRecyclerView(queueControlBinding.playQueue);
    }

    private void buildMetadata() {
        queueControlBinding.metadata.setOnClickListener(this);
        queueControlBinding.songName.setSelected(true);
        queueControlBinding.artistName.setSelected(true);
    }

    private void buildSeekBar() {
        queueControlBinding.seekBar.setOnSeekBarChangeListener(this);
        queueControlBinding.liveSync.setOnClickListener(this);
    }

    private void buildControls() {
        queueControlBinding.controlRepeat.setOnClickListener(this);
        queueControlBinding.controlBackward.setOnClickListener(this);
        queueControlBinding.controlFastRewind.setOnClickListener(this);
        queueControlBinding.controlPlayPause.setOnClickListener(this);
        queueControlBinding.controlFastForward.setOnClickListener(this);
        queueControlBinding.controlForward.setOnClickListener(this);
        queueControlBinding.controlShuffle.setOnClickListener(this);
    }

    ////////////////////////////////////////////////////////////////////////////
    // Component Helpers
    ////////////////////////////////////////////////////////////////////////////

    private OnScrollBelowItemsListener getQueueScrollListener() {
        return new OnScrollBelowItemsListener() {
            @Override
            public void onScrolledDown(final RecyclerView recyclerView) {
                if (player != null && player.getPlayQueue() != null
                        && !player.getPlayQueue().isComplete()) {
                    player.getPlayQueue().fetch();
                } else {
                    queueControlBinding.playQueue.clearOnScrollListeners();
                }
            }
        };
    }

    private ItemTouchHelper.SimpleCallback getItemTouchCallback() {
        return new PlayQueueItemTouchCallback() {
            @Override
            public void onMove(final int sourceIndex, final int targetIndex) {
                if (player != null) {
                    player.getPlayQueue().move(sourceIndex, targetIndex);
                }
            }

            @Override
            public void onSwiped(final int index) {
                if (index != -1) {
                    player.getPlayQueue().remove(index);
                }
            }
        };
    }

    private PlayQueueItemBuilder.OnSelectedListener getOnSelectedListener() {
        return new PlayQueueItemBuilder.OnSelectedListener() {
            @Override
            public void selected(final PlayQueueItem item, final View view) {
                if (player != null) {
                    player.selectQueueItem(item);
                }
            }

            @Override
            public void held(final PlayQueueItem item, final View view) {
                if (player != null && player.getPlayQueue().indexOf(item) != -1) {
                    openPopupMenu(player.getPlayQueue(), item, view, false,
                            getSupportFragmentManager(), PlayQueueActivity.this);
                }
            }

            @Override
            public void onStartDrag(final PlayQueueItemHolder viewHolder) {
                if (itemTouchHelper != null) {
                    itemTouchHelper.startDrag(viewHolder);
                }
            }
        };
    }

    private void scrollToSelected() {
        if (player == null) {
            return;
        }

        final int currentPlayingIndex = player.getPlayQueue().getIndex();
        final int currentVisibleIndex;
        if (queueControlBinding.playQueue.getLayoutManager() instanceof LinearLayoutManager) {
            final LinearLayoutManager layout =
                    (LinearLayoutManager) queueControlBinding.playQueue.getLayoutManager();
            currentVisibleIndex = layout.findFirstVisibleItemPosition();
        } else {
            currentVisibleIndex = 0;
        }

        final int distance = Math.abs(currentPlayingIndex - currentVisibleIndex);
        if (distance < SMOOTH_SCROLL_MAXIMUM_DISTANCE) {
            queueControlBinding.playQueue.smoothScrollToPosition(currentPlayingIndex);
        } else {
            queueControlBinding.playQueue.scrollToPosition(currentPlayingIndex);
        }
    }

    private void updateQueueTime(final int currentProgress) {
        if (player == null || player.getPlayQueue() == null) {
            queueControlBinding.queueTotalDuration.setVisibility(View.GONE);
            return;
        }

        final PlayQueue playQueue = player.getPlayQueue();
        final List<PlayQueueItem> streams = playQueue.getStreams();
        final int currentIndex = playQueue.getIndex();

        if (streams.isEmpty() || currentIndex < 0 || currentIndex >= streams.size()) {
            queueControlBinding.queueTotalDuration.setVisibility(View.GONE);
            return;
        }

        final long before = streams.subList(0, currentIndex).stream()
                .mapToLong(PlayQueueItem::getDuration)
                .sum();

        final long total = streams.stream()
                .mapToLong(PlayQueueItem::getDuration)
                .sum();

        final long queueProgress = before + currentProgress / 1000L;
        final String totalDuration = Localization.getDurationString(total);

        // Calculate the max width for the queue time to prevent resetting the artist marquee's
        // scrolling position when the artist name is longer than the space available.
        // Without a fixed width the scrolling position is reset every second when updating
        // the text and thus the width of queueTotalDuration.

        // Use the widest digit for the progress part while preserving its duration format.
        final StringBuilder widestProgressDuration = new StringBuilder(totalDuration.length());
        for (int i = 0; i < totalDuration.length(); i++) {
            final char character = totalDuration.charAt(i);
            widestProgressDuration.append(Character.isDigit(character) ? '8' : character);
        }

        final TextView queueDuration = queueControlBinding.queueTotalDuration;
        final float progressWidth = queueDuration.getPaint()
                .measureText(widestProgressDuration.toString());
        final float totalWidth = queueDuration.getPaint().measureText(totalDuration);
        final float separatorWidth = queueDuration.getPaint().measureText(" / ");

        final int durationWidth = Math.round(progressWidth + separatorWidth + totalWidth);

        if (queueDurationWidth != durationWidth) {
            queueDuration.setWidth(durationWidth);
            queueDurationWidth = durationWidth;
        }

        queueDuration.setText(
                Localization.getDurationString(queueProgress) + " / " + totalDuration
        );
        queueDuration.setVisibility(View.VISIBLE);
    }

    ////////////////////////////////////////////////////////////////////////////
    // Component On-Click Listener
    ////////////////////////////////////////////////////////////////////////////

    @Override
    public void onClick(final View view) {
        if (player == null) {
            return;
        }

        if (view.getId() == queueControlBinding.controlRepeat.getId()) {
            player.cycleNextRepeatMode();
        } else if (view.getId() == queueControlBinding.controlBackward.getId()) {
            player.playPrevious();
        } else if (view.getId() == queueControlBinding.controlFastRewind.getId()) {
            player.fastRewind();
        } else if (view.getId() == queueControlBinding.controlPlayPause.getId()) {
            player.playPause();
        } else if (view.getId() == queueControlBinding.controlFastForward.getId()) {
            player.fastForward();
        } else if (view.getId() == queueControlBinding.controlForward.getId()) {
            player.playNext();
        } else if (view.getId() == queueControlBinding.controlShuffle.getId()) {
            player.toggleShuffleModeEnabled();
        } else if (view.getId() == queueControlBinding.metadata.getId()) {
            scrollToSelected();
        } else if (view.getId() == queueControlBinding.liveSync.getId()) {
            player.seekToDefault();
        }
    }

    ////////////////////////////////////////////////////////////////////////////
    // Playback Parameters
    ////////////////////////////////////////////////////////////////////////////

    private void openPlaybackParameterDialog() {
        if (player == null) {
            return;
        }
        PlaybackParameterDialog.newInstance(player.getPlaybackSpeed(), player.getPlaybackPitch(),
                player.getPlaybackSkipSilence(), this).show(getSupportFragmentManager(), TAG);
    }

    @Override
    public void onPlaybackParameterChanged(final float playbackTempo, final float playbackPitch,
                                           final boolean playbackSkipSilence) {
        if (player != null) {
            player.setPlaybackParameters(playbackTempo, playbackPitch, playbackSkipSilence);
            onPlaybackParameterChanged(player.getPlaybackParameters());
        }
    }

    ////////////////////////////////////////////////////////////////////////////
    // Seekbar Listener
    ////////////////////////////////////////////////////////////////////////////

    @Override
    public void onProgressChanged(final SeekBar seekBar, final int progress,
                                  final boolean fromUser) {
        if (fromUser) {
            final String seekTime = Localization.getDurationString(progress / 1000);
            queueControlBinding.currentTime.setText(seekTime);
            queueControlBinding.seekDisplay.setText(seekTime);
        }
    }

    @Override
    public void onStartTrackingTouch(final SeekBar seekBar) {
        seeking = true;
        queueControlBinding.seekDisplay.setVisibility(View.VISIBLE);
    }

    @Override
    public void onStopTrackingTouch(final SeekBar seekBar) {
        if (player != null) {
            player.seekTo(seekBar.getProgress());
        }
        queueControlBinding.seekDisplay.setVisibility(View.GONE);
        seeking = false;
    }

    ////////////////////////////////////////////////////////////////////////////
    // Binding Service Listener
    ////////////////////////////////////////////////////////////////////////////

    @Override
    public void onQueueUpdate(@Nullable final PlayQueue queue) {
        if (queue == null) {
            queueControlBinding.playQueue.setAdapter(null);
        } else {
            final PlayQueueAdapter adapter = new PlayQueueAdapter(this, queue);
            adapter.setSelectedListener(getOnSelectedListener());
            queueControlBinding.playQueue.setAdapter(adapter);
        }
    }

    @Override
    public void onPlaybackUpdate(final int state, final int repeatMode, final boolean shuffled,
                                 final PlaybackParameters parameters) {
        zkPlaying = state == Player.STATE_PLAYING;
        refreshZkVisualizer();
        onStateChanged(state);
        onPlayModeChanged(repeatMode, shuffled);
        onPlaybackParameterChanged(parameters);
        onMaybeMuteChanged();
    }

    @Override
    public void onProgressUpdate(final int currentProgress, final int duration,
                                 final int bufferPercent) {
        if (zkPlaying && zkVisualEnabled()) refreshZkVisualizer();
        // Set buffer progress
        queueControlBinding.seekBar.setSecondaryProgress((int) (queueControlBinding.seekBar.getMax()
                * ((float) bufferPercent / 100)));

        // Set Duration
        queueControlBinding.seekBar.setMax(duration);
        queueControlBinding.endTime.setText(Localization.getDurationString(duration / 1000));

        // Set current time if not seeking
        if (!seeking) {
            queueControlBinding.seekBar.setProgress(currentProgress);
            queueControlBinding.currentTime.setText(Localization
                    .getDurationString(currentProgress / 1000));
        }

        if (player != null) {
            queueControlBinding.liveSync.setClickable(!player.isLiveEdge());
        }

        // this will make sure progressCurrentTime has the same width as progressEndTime
        final ViewGroup.LayoutParams currentTimeParams =
                queueControlBinding.currentTime.getLayoutParams();
        currentTimeParams.width = queueControlBinding.endTime.getWidth();
        queueControlBinding.currentTime.setLayoutParams(currentTimeParams);
        updateQueueTime(currentProgress);
    }

    @Override
    public void onMetadataUpdate(final StreamInfo info, final PlayQueue queue) {
        if (info != null) {
            final String track = info.getUrl();
            final android.content.SharedPreferences prefs =
                    androidx.preference.PreferenceManager.getDefaultSharedPreferences(this);
            if (zkLastTrack != null && !zkLastTrack.equals(track)
                    && prefs.getBoolean("zk_track_theme", false)) {
                final int next = (Math.max(0, Math.min(5,
                        prefs.getInt("zk_visual_theme", 0))) + 1) % 6;
                prefs.edit().putInt("zk_visual_theme", next).apply();
                applyZkPlayerTheme();
            }
            zkLastTrack = track;
            org.schabi.newpipe.util.image.CoilHelper.INSTANCE.loadThumbnail(
                    queueControlBinding.zkCover, info.getThumbnails());
            if (!prefs.getBoolean("zk_reduce_effects", false)) {
                queueControlBinding.zkCover.animate().cancel();
                queueControlBinding.zkCover.setAlpha(.65f);
                queueControlBinding.zkCover.setScaleX(.94f);
                queueControlBinding.zkCover.setScaleY(.94f);
                queueControlBinding.zkCover.animate().alpha(1f).scaleX(1f).scaleY(1f)
                        .setDuration(300).start();
            }
            queueControlBinding.songName.setText(info.getName());
            queueControlBinding.artistName.setText(info.getUploaderName());

            queueControlBinding.endTime.setVisibility(View.GONE);
            queueControlBinding.liveSync.setVisibility(View.GONE);
            switch (info.getStreamType()) {
                case LIVE_STREAM:
                case AUDIO_LIVE_STREAM:
                    queueControlBinding.liveSync.setVisibility(View.VISIBLE);
                    break;
                default:
                    queueControlBinding.endTime.setVisibility(View.VISIBLE);
                    break;
            }

            scrollToSelected();
        }
    }

    @Override
    public void onServiceStopped() {
        unbind();
        finish();
    }

    ////////////////////////////////////////////////////////////////////////////
    // Binding Service Helper
    ////////////////////////////////////////////////////////////////////////////

    private void onStateChanged(final int state) {
        final ImageButton playPauseButton = queueControlBinding.controlPlayPause;
        switch (state) {
            case Player.STATE_PAUSED:
                playPauseButton.setImageResource(R.drawable.ic_play_arrow);
                playPauseButton.setContentDescription(getString(R.string.play));
                break;
            case Player.STATE_PLAYING:
                playPauseButton.setImageResource(R.drawable.ic_pause);
                playPauseButton.setContentDescription(getString(R.string.pause));
                break;
            case Player.STATE_COMPLETED:
                playPauseButton.setImageResource(R.drawable.ic_replay);
                playPauseButton.setContentDescription(getString(R.string.replay));
                break;
            default:
                break;
        }

        switch (state) {
            case Player.STATE_PAUSED:
            case Player.STATE_PLAYING:
            case Player.STATE_COMPLETED:
                queueControlBinding.controlPlayPause.setClickable(true);
                queueControlBinding.controlPlayPause.setVisibility(View.VISIBLE);
                queueControlBinding.controlProgressBar.setVisibility(View.GONE);
                break;
            default:
                queueControlBinding.controlPlayPause.setClickable(false);
                queueControlBinding.controlPlayPause.setVisibility(View.INVISIBLE);
                queueControlBinding.controlProgressBar.setVisibility(View.VISIBLE);
                break;
        }
    }

    private void onPlayModeChanged(final int repeatMode, final boolean shuffled) {
        switch (repeatMode) {
            case com.google.android.exoplayer2.Player.REPEAT_MODE_OFF:
                queueControlBinding.controlRepeat.setImageResource(
                        com.google.android.exoplayer2.ui.R.drawable.exo_controls_repeat_off);
                break;
            case com.google.android.exoplayer2.Player.REPEAT_MODE_ONE:
                queueControlBinding.controlRepeat.setImageResource(
                        com.google.android.exoplayer2.ui.R.drawable.exo_controls_repeat_one);
                break;
            case com.google.android.exoplayer2.Player.REPEAT_MODE_ALL:
                queueControlBinding.controlRepeat.setImageResource(
                        com.google.android.exoplayer2.ui.R.drawable.exo_controls_repeat_all);
                break;
        }

        final int shuffleAlpha = shuffled ? 255 : 77;
        queueControlBinding.controlShuffle.setImageAlpha(shuffleAlpha);
    }

    private void onPlaybackParameterChanged(@Nullable final PlaybackParameters parameters) {
        if (parameters != null && menu != null && player != null) {
            final MenuItem item = menu.findItem(R.id.action_playback_speed);
            item.setTitle(formatSpeed(parameters.speed));
        }
    }

    private void onMaybeMuteChanged() {
        if (menu != null && player != null) {
            final MenuItem item = menu.findItem(R.id.action_mute);

            //Change the mute-button item in ActionBar
            //1) Text change:
            item.setTitle(player.isMuted() ? R.string.unmute : R.string.mute);

            //2) Icon change accordingly to current App Theme
            // using rootView.getContext() because getApplicationContext() didn't work
            item.setIcon(player.isMuted() ? R.drawable.ic_volume_off : R.drawable.ic_volume_up);
        }
    }

    @Override
    public void onAudioTrackUpdate() {
        buildAudioTrackMenu();
    }

    private void buildAudioTrackMenu() {
        if (menu == null) {
            return;
        }

        final MenuItem audioTrackSelector = menu.findItem(R.id.action_audio_track);
        final List<AudioStream> availableStreams =
                Optional.ofNullable(player)
                        .map(Player::getCurrentMetadata)
                        .flatMap(MediaItemTag::getMaybeAudioTrack)
                        .map(MediaItemTag.AudioTrack::getAudioStreams)
                        .orElse(null);
        final Optional<AudioStream> selectedAudioStream = Optional.ofNullable(player)
                .flatMap(Player::getSelectedAudioStream);

        if (availableStreams == null || availableStreams.size() < 2
                || selectedAudioStream.isEmpty()) {
            audioTrackSelector.setVisible(false);
        } else {
            final SubMenu audioTrackMenu = audioTrackSelector.getSubMenu();
            audioTrackMenu.clear();

            for (int i = 0; i < availableStreams.size(); i++) {
                final AudioStream audioStream = availableStreams.get(i);
                audioTrackMenu.add(MENU_ID_AUDIO_TRACK, i, Menu.NONE,
                        Localization.audioTrackName(this, audioStream));
            }

            final AudioStream s = selectedAudioStream.get();
            final String trackName = Localization.audioTrackName(this, s);
            audioTrackSelector.setTitle(
                    getString(R.string.play_queue_audio_track, trackName));

            final String shortName = s.getAudioLocale() != null
                    ? s.getAudioLocale().getLanguage() : trackName;
            audioTrackSelector.setTitleCondensed(
                    shortName.substring(0, Math.min(shortName.length(), 2)));
            audioTrackSelector.setVisible(true);
        }
    }

    /**
     * Called when an item from the audio track selector is selected.
     *
     * @param itemId index of the selected item
     */
    private void onAudioTrackClick(final int itemId) {
        if (player.getCurrentMetadata() == null) {
            return;
        }
        player.getCurrentMetadata().getMaybeAudioTrack().ifPresent(audioTrack -> {
            final List<AudioStream> availableStreams = audioTrack.getAudioStreams();
            final int selectedStreamIndex = audioTrack.getSelectedAudioStreamIndex();
            if (selectedStreamIndex == itemId || availableStreams.size() <= itemId) {
                return;
            }

            final String newAudioTrack = availableStreams.get(itemId).getAudioTrackId();
            player.setAudioTrack(newAudioTrack);
        });
    }
}
