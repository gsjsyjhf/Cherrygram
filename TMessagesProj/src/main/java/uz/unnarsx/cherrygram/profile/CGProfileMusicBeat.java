/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

// [Meerogram transfer] Reconstructed from the official Cherrygram 11.7.0
// release build (the feature class is compiled into the official APK but its
// source is not published). The logic below is a 1:1 port of the release
// implementation, recovered from the official universal APK distributed on
// the author's releases page.

package uz.unnarsx.cherrygram.profile;

import java.nio.ByteBuffer;
import java.util.Iterator;
import java.util.concurrent.CopyOnWriteArrayList;

public class CGProfileMusicBeat {

    public static final long DISPATCH_DELAY_MS = 80L;

    private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private int bytesPerSample;
    private boolean floatEncoding;
    private int channels;
    private int framesPerWindow;
    private double windowEnergy;
    private int windowFrames;
    private float smoothAlpha;
    private float derivAlpha;
    private float beat;
    private float longAverage;
    private float midAverage;
    private float floor;
    private int cooldown;
    private boolean armed;
    private float[] instantArr, env1Arr, env2Arr, env3Arr, env4Arr, env5Arr;

    public interface Listener {
        void onBeat(float beat);
    }

    public static void addListener(Listener listener) {
        LISTENERS.addIfAbsent(listener);
    }

    public static void removeListener(Listener listener) {
        LISTENERS.remove(listener);
    }

    public static boolean hasListeners() {
        return !LISTENERS.isEmpty();
    }

    public static void dispatch(float beat) {
        float value = Float.isFinite(beat) ? Math.max(0.0f, Math.min(1.0f, beat)) : 0.0f;
        Iterator<Listener> it = LISTENERS.iterator();
        while (it.hasNext()) {
            it.next().onBeat(value);
        }
    }

    public void configure(int sampleRateHz, int channelCount, int encoding) {
        int bytes;
        switch (encoding) {
            case 2: bytes = 2; break;   // ENCODING_PCM_16BIT
            case 3: bytes = 1; break;
            case 4: bytes = 4; break;   // ENCODING_PCM_FLOAT
            case 21: bytes = 3; break;  // ENCODING_PCM_24BIT
            case 22: bytes = 4; break;  // ENCODING_PCM_32BIT
            default: bytes = 0; break;
        }
        this.bytesPerSample = bytes;
        this.floatEncoding = encoding == 4;
        if (sampleRateHz <= 0 || channelCount <= 0 || channelCount > 8) {
            channelCount = 0;
        }
        this.channels = channelCount;
        int rate = Math.max(1, sampleRateHz);
        this.framesPerWindow = Math.max(1, rate / 100);
        this.smoothAlpha = (float) Math.exp(-188.49555921538757 / rate);
        this.derivAlpha = 1.0f - (float) Math.exp(-1005.3096491487338 / rate);
        int n = this.channels;
        this.instantArr = new float[n];
        this.env1Arr = new float[n];
        this.env2Arr = new float[n];
        this.env3Arr = new float[n];
        this.env4Arr = new float[n];
        this.env5Arr = new float[n];
        this.cooldown = 0;
        this.windowFrames = 0;
        this.windowEnergy = 0.0;
        this.beat = 0.0f;
        this.longAverage = 0.0f;
        this.midAverage = 0.0f;
        this.floor = 0.03f;
        this.armed = true;
    }

    public float consume(ByteBuffer buffer) {
        int bytesPerFrame = channels * bytesPerSample;
        if (bytesPerFrame == 0) {
            return -1.0f;
        }
        int limit = buffer.limit() - bytesPerFrame;
        float result = -1.0f;
        for (int offset = buffer.position(); offset <= limit; offset += bytesPerFrame) {
            double energy = 0.0;
            for (int ch = 0; ch < channels; ch++) {
                int index = bytesPerSample * ch + offset;
                int raw = 0;
                for (int b = 0; b < bytesPerSample; b++) {
                    raw |= (buffer.get(index + b) & 255) << (b << 3);
                }
                float sample;
                if (floatEncoding) {
                    sample = Float.intBitsToFloat(raw);
                } else if (bytesPerSample == 1) {
                    sample = (raw - 128) / 128.0f;
                } else {
                    sample = (raw << (32 - (bytesPerSample << 3))) / 2147483648.0f;
                }
                if (!Float.isFinite(sample)) {
                    sample = 0.0f;
                }
                sample = Math.max(-1.0f, Math.min(1.0f, sample));
                env1Arr[ch] = smoothAlpha * (env1Arr[ch] + sample - instantArr[ch]);
                instantArr[ch] = sample;
                env2Arr[ch] += derivAlpha * (env1Arr[ch] - env2Arr[ch]);
                env3Arr[ch] += derivAlpha * (env2Arr[ch] - env3Arr[ch]);
                env4Arr[ch] += derivAlpha * (env3Arr[ch] - env4Arr[ch]);
                env5Arr[ch] += derivAlpha * (env4Arr[ch] - env5Arr[ch]);
                energy += (double) (env5Arr[ch] * env5Arr[ch]);
            }
            windowEnergy += energy / channels;
            windowFrames++;
            if (windowFrames == framesPerWindow) {
                result = Math.max(result, computeBeat());
                windowEnergy = 0.0;
                windowFrames = 0;
            }
        }
        return result;
    }

    private float computeBeat() {
        float average = (float) Math.sqrt(windowEnergy / framesPerWindow);
        midAverage += (average - midAverage) * 0.5f;
        longAverage += (midAverage - longAverage) * 0.04f;
        floor = Math.max(average, floor * 0.995f);
        beat *= 0.9f;
        if (beat < 0.001f) {
            beat = 0.0f;
        }
        if (cooldown > 0) {
            cooldown--;
        }
        if (midAverage < Math.max(0.003f, longAverage * 1.1f)) {
            armed = true;
        }
        if (armed && cooldown == 0 && midAverage > Math.max(0.0045f, longAverage * 1.5f)
                && midAverage - average > Math.max(8.0E-4f, floor * 0.025f)) {
            beat = Math.min(1.0f, (midAverage - longAverage) / Math.max(0.02f, floor) + 0.65f);
            cooldown = 13;
            armed = false;
        }
        return beat;
    }
}
