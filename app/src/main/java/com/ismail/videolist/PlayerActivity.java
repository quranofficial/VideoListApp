package com.ismail.videolist;

import android.content.pm.ActivityInfo;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

@UnstableApi
public class PlayerActivity extends AppCompatActivity {
    ExoPlayer player;
    PlayerView pv;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pv = new PlayerView(this);
        pv.setBackgroundColor(0xFF000000);
        setContentView(pv);
        player = new ExoPlayer.Builder(this).build();
        pv.setPlayer(player);
        pv.setControllerShowTimeoutMs(3000);
        pv.setFullscreenButtonClickListener(this::setFs);
        player.setMediaItem(MediaItem.fromUri(getIntent().getStringExtra("url")));
        player.prepare();
        player.play();
    }

    void setFs(boolean on) {
        setRequestedOrientation(on ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        WindowInsetsControllerCompat c = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (on) {
            c.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            c.hide(WindowInsetsCompat.Type.systemBars());
        } else {
            c.show(WindowInsetsCompat.Type.systemBars());
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (player != null) player.pause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (player != null) {
            player.release();
            player = null;
        }
    }
}
