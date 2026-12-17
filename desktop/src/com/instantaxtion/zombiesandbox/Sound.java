package com.instantaxtion.zombiesandbox;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * ((1.0 desktop) The sound for the desktop: the game's own {@link Mixer} for the effects and ambience, and the music
 * mixed in with them, out through one Java Sound line. The sounds are made by {@link Synth} the first time and kept
 * as WAV files, as on a phone.
 */
final class Sound {
    private static final int AUDIO_VERSION = 12;
    private static final int MUSIC_VERSION = 3;
    private static final int RATE = 44100, BLOCK = 512;

    private final Context ctx;
    private final Sfx.Fatigue fatigue = new Sfx.Fatigue();
    private final short[][] tracks = new short[Synth.TRACKS][];
    private Mixer mixer;
    private SourceDataLine line;
    private Thread audio;
    private final Object lock = new Object();

    private volatile int wantTrack = -1;
    private int playingTrack = -1, fadingTrack = -1;
    private double playPos, fadePos;
    private float fadeIn = 1, fadeOut = 0, duck = 1;
    private volatile float musicVol = 0.5f, sfxVol = 0.75f, intensityGain = 1;
    private volatile boolean paused, released;

    Sound(Context context) {
        ctx = context.getApplicationContext();
        startOutput();
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                prepareAudio();
            }
        }, "synth");
        t.setPriority(Thread.MIN_PRIORITY);
        t.setDaemon(true);
        t.start();
    }

    private void startOutput() {
        try {
            AudioFormat fmt = new AudioFormat(RATE, 16, 2, true, false);
            SourceDataLine l = AudioSystem.getSourceDataLine(fmt);
            l.open(fmt, BLOCK * 4 * 6);
            line = l;
            mixer = new Mixer(RATE);
            mixer.setMaster(sfxVol);
            line.start();
            audio = new Thread(new Runnable() {
                @Override
                public void run() {
                    pump();
                }
            }, "audio");
            audio.setDaemon(true);
            audio.setPriority(Thread.MAX_PRIORITY);
            audio.start();
        } catch (Throwable e) {
            line = null;
            mixer = null;
        }
    }

    private void pump() {
        float[] buf = new float[BLOCK * 2];
        byte[] out = new byte[BLOCK * 4];
        int faults = 0;
        while (!released) {
            synchronized (lock) {
                while (paused && !released) {
                    try {
                        lock.wait();
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }
            if (released) return;
            try {
                mixer.render(buf, BLOCK);
            } catch (RuntimeException e) {
                java.util.Arrays.fill(buf, 0);
                if (++faults > 50) return;
            }
            music(buf);
            for (int i = 0; i < BLOCK * 2; i++) {
                float v = buf[i];
                int s = (int) (v * 32767);
                if (s > 32767) s = 32767;
                else if (s < -32768) s = -32768;
                out[2 * i] = (byte) s;
                out[2 * i + 1] = (byte) (s >> 8);
            }
            line.write(out, 0, out.length);
        }
    }

    /** The music, mixed in: the piece playing, the one fading out under it, ducked under the fighting. */
    private void music(float[] buf) {
        int want = wantTrack;
        if (want != playingTrack && (want < 0 || tracks[want] != null)) {
            fadingTrack = playingTrack;
            fadePos = playPos;
            fadeOut = 1;
            playingTrack = want;
            playPos = 0;
            fadeIn = fadingTrack >= 0 ? 0 : 1;
        }
        float loud = mixer.loudness();
        float target = 1 - 0.45f * Math.min(1, loud / 0.6f);
        duck += (target - duck) * (target < duck ? 0.5f : 0.06f);
        float vol = musicVol * duck * intensityGain * 0.9f;
        double step = Synth.RATE / (double) RATE;
        float fadeStep = BLOCK / (RATE * 1.5f);
        short[] a = playingTrack >= 0 ? tracks[playingTrack] : null, b = fadingTrack >= 0 ? tracks[fadingTrack] : null;
        for (int i = 0; i < BLOCK; i++) {
            float m = 0;
            if (a != null && a.length > 0) {
                m += a[(int) playPos % a.length] / 32768f * fadeIn;
                playPos += step;
                if (playPos >= a.length) playPos -= a.length;
            }
            if (b != null && b.length > 0 && fadeOut > 0) {
                m += b[(int) fadePos % b.length] / 32768f * fadeOut;
                fadePos += step;
                if (fadePos >= b.length) fadePos -= b.length;
            }
            m *= vol;
            buf[2 * i] += m;
            buf[2 * i + 1] += m;
        }
        fadeIn = Math.min(1, fadeIn + fadeStep);
        fadeOut = Math.max(0, fadeOut - fadeStep);
        if (fadeOut <= 0) fadingTrack = -1;
    }

    void play(int id, float volume, float pan) {
        play(id, volume, pan, 0);
    }

    void play(int id, float volume, float pan, float distance) {
        if (released || paused || mixer == null || sfxVol <= 0 || !mixer.ready(id)) return;
        float g = fatigue.gain(id, System.nanoTime() / 1000000L);
        if (g <= 0) return;
        mixer.trigger(id, Math.max(0, volume) * g, pan, distance, 1);
    }

    void setLoop(int loop, float gain, float pan, float muffle) {
        if (mixer != null) mixer.setLoop(loop, gain, pan, muffle);
    }

    void setMix(float[] buses, float ambience, boolean mono, boolean night) {
        if (mixer == null) return;
        for (int b = 0; b < buses.length && b < Sfx.BUSES; b++) mixer.setBus(b, buses[b]);
        mixer.setAmbience(ambience);
        mixer.setMono(mono);
        mixer.setNight(night);
    }

    void shock(float amount) {
        if (mixer != null && !paused) mixer.shock(amount);
    }

    private void prepareAudio() {
        File dir = ctx.getCacheDir();
        File[] old = dir.listFiles();
        if (old != null)
            for (File o : old) {
                String n = o.getName();
                if ((n.startsWith("music") && !n.startsWith("music" + MUSIC_VERSION + "_")) || (n.startsWith("sfx") && !n.startsWith("sfx" + AUDIO_VERSION + "_"))
                        || n.endsWith(".part")) o.delete();
            }
        for (int i = 0; i < Sfx.COUNT && !released; i++) {
            if (mixer == null) break;
            short[][] takes = new short[Sfx.VARIANTS[i]][];
            int got = 0;
            for (int v = 0; v < takes.length; v++) {
                short[] s = loadOrMake(new File(dir, "sfx" + AUDIO_VERSION + "_" + i + "_" + v + ".wav"), i, v);
                if (s != null) takes[got++] = s;
            }
            if (got > 0) mixer.setSamples(i, got == takes.length ? takes : java.util.Arrays.copyOf(takes, got));
        }
        for (int l = 0; l < Sfx.LOOPS && !released && mixer != null; l++) {
            if (l >= Sfx.SYNTH_LOOPS) {
                short[] r = Recorded.decode(ctx, Sfx.LOOP_RES[l], Synth.RATE);
                if (r != null) mixer.setLoopSamples(l, r);
                continue;
            }
            File f = new File(dir, "sfx" + AUDIO_VERSION + "_loop" + l + ".wav");
            short[] s = f.exists() ? readWav(f) : null;
            if (s == null) {
                try {
                    s = Synth.ambience(l);
                    writeSafely(f, s);
                } catch (Exception e) {
                    s = null;
                }
            }
            if (s != null && s.length > 100) mixer.setLoopSamples(l, s);
        }
        for (int t = 0; t < Synth.TRACKS && !released; t++) {
            File f = new File(dir, "music" + MUSIC_VERSION + "_" + t + ".wav");
            short[] s = f.exists() ? readWav(f) : null;
            if (s == null) {
                try {
                    s = Synth.music(t);
                    writeSafely(f, s);
                } catch (Exception e) {
                    continue;
                }
            }
            tracks[t] = s;
        }
    }

    private static short[] loadOrMake(File f, int id, int variant) {
        if (f.exists()) {
            short[] s = readWav(f);
            if (s != null) return s;
            f.delete();
        }
        try {
            short[] s = Synth.effect(id, variant);
            writeSafely(f, s);
            return s;
        } catch (Exception e) {
            return null;
        }
    }

    private static short[] readWav(File f) {
        long len = f.length();
        if (len <= 44 || len > 64L * 1024 * 1024) return null;
        byte[] b = new byte[(int) len];
        try {
            FileInputStream in = new FileInputStream(f);
            try {
                int at = 0;
                while (at < b.length) {
                    int n = in.read(b, at, b.length - at);
                    if (n < 0) return null;
                    at += n;
                }
            } finally {
                in.close();
            }
        } catch (Exception e) {
            return null;
        }
        if (b[0] != 'R' || b[1] != 'I' || b[8] != 'W') return null;
        short[] s = new short[(b.length - 44) / 2];
        for (int i = 0; i < s.length; i++) s[i] = (short) ((b[44 + i * 2] & 0xFF) | (b[45 + i * 2] << 8));
        return s;
    }

    private static void writeSafely(File f, short[] samples) throws Exception {
        File tmp = new File(f.getPath() + ".part");
        Synth.writeWav(tmp, samples);
        if (!tmp.renameTo(f)) {
            tmp.delete();
            throw new java.io.IOException("Could not keep " + f);
        }
    }

    void setVolumes(float music, float sfx) {
        musicVol = music;
        sfxVol = sfx;
        if (mixer != null) mixer.setMaster(sfx);
    }

    void setIntensity(float i) {
        intensityGain = 0.55f + 0.45f * Math.max(0, Math.min(1, i));
    }

    void playTrack(int track) {
        wantTrack = track;
    }

    void pause() {
        paused = true;
    }

    void resume() {
        synchronized (lock) {
            paused = false;
            lock.notifyAll();
        }
    }

    void release() {
        released = true;
        synchronized (lock) {
            lock.notifyAll();
        }
        if (line != null) {
            try {
                line.stop();
                line.close();
            } catch (Exception ignored) {
            }
        }
    }
}
