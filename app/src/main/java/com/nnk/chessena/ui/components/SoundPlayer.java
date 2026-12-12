package com.nnk.chessena.ui.components;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import com.nnk.chessena.R;

/** Âm thanh đi quân / ăn quân (move.mp3, capture.mp3 từ bản web). */
public class SoundPlayer {
    private final SoundPool pool;
    private final int moveId;
    private final int captureId;

    public SoundPlayer(Context context) {
        pool = new SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .build();
        Context app = context.getApplicationContext();
        moveId = pool.load(app, R.raw.move, 1);
        captureId = pool.load(app, R.raw.capture, 1);
    }

    public void play(boolean capture) {
        pool.play(capture ? captureId : moveId, 1f, 1f, 1, 0, 1f);
    }

    public void release() {
        pool.release();
    }
}
