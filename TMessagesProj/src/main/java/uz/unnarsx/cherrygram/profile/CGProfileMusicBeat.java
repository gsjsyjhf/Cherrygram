/**
 * This is the source code of Cherrygram for Android.
 * Copyright github.com/arsLan4k1390, 2022-2026.
 * Licensed under the GNU GPL v. 3 or later.
 *
 * [Meero restore] كاشف إيقاع الموسيقى — يغذي تأثير النبض في غلاف الأفاتار.
 * أعيد بناؤه لتطابق واجهة الاستدعاء في VideoPlayer.VisualizerBufferSink.
 */
package uz.unnarsx.cherrygram.profile;

import android.media.AudioFormat;

import java.nio.ByteBuffer;
import java.util.concurrent.CopyOnWriteArrayList;

public class CGProfileMusicBeat {

    public static final long DISPATCH_DELAY_MS = 100L;

    public interface BeatListener {
        void onBeat(float intensity);
    }

    private static final CopyOnWriteArrayList<BeatListener> listeners = new CopyOnWriteArrayList<>();

    public static void addListener(BeatListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public static void removeListener(BeatListener listener) {
        listeners.remove(listener);
    }

    public static boolean hasListeners() {
        return !listeners.isEmpty();
    }

    public static void dispatch(float intensity) {
        for (BeatListener listener : listeners) {
            try {
                listener.onBeat(intensity);
            } catch (Throwable ignore) {}
        }
    }

    private int sampleRateHz = 48000;
    private int channelCount = 1;
    private int encoding = AudioFormat.ENCODING_PCM_16BIT;

    private float previousEnergy = 0f;
    private long lastBeatTime = 0;

    public void configure(int sampleRateHz, int channelCount, int encoding) {
        this.sampleRateHz = sampleRateHz;
        this.channelCount = Math.max(1, channelCount);
        this.encoding = encoding;
        this.previousEnergy = 0f;
    }

    /**
     * يحلل طاقة العينة ويعيد شدة الإيقاع (0..1) عند قفزة الطاقة، أو -1 عند غياب النبض.
     */
    public float consume(ByteBuffer buffer) {
        try {
            if (buffer == null || buffer.remaining() <= 0) {
                return -1f;
            }
            int frames = buffer.remaining() / (2 * channelCount);
            if (frames <= 0) {
                return -1f;
            }
            double sum = 0;
            int count = 0;
            int limit = Math.min(frames, 2048);
            for (int i = 0; i < limit; i++) {
                for (int c = 0; c < channelCount; c++) {
                    short s = buffer.getShort();
                    float v = s / 32768f;
                    sum += v * v;
                    count++;
                }
            }
            buffer.position(buffer.position() - count * 2);
            if (count == 0) {
                return -1f;
            }
            float energy = (float) Math.sqrt(sum / count);
            float energyDelta = energy - previousEnergy;
            previousEnergy = previousEnergy * 0.6f + energy * 0.4f;

            long now = System.currentTimeMillis();
            if (energy > 0.05f && energyDelta > 0.018f && now - lastBeatTime > 180) {
                lastBeatTime = now;
                return Math.min(1f, Math.max(0.15f, energy * 3f));
            }
            return -1f;
        } catch (Throwable ignore) {
            return -1f;
        }
    }
}
