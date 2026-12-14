package com.instantaxtion.zombiesandbox;

import android.content.Context;

/**
 * ((1.0 desktop) The recorded ambience loops, unpacked by the desktop build into raw 16-bit mono at Synth.RATE
 * (see desktop/build-desktop.sh) and read from inside the game's jar.
 */
final class Recorded {
    private Recorded() {
    }

    private static final String[] NAMES = {null, "amb_fire", "amb_rotor", "amb_engine", "amb_boat"};

    static short[] decode(Context ctx, int resId, int rate) {
        if (resId <= 0 || resId >= NAMES.length) return null;
        try {
            java.io.InputStream in = Recorded.class.getResourceAsStream("/raw/" + NAMES[resId] + ".pcm");
            if (in == null) return null;
            java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[1 << 16];
            int n;
            while ((n = in.read(b)) > 0) buf.write(b, 0, n);
            in.close();
            byte[] all = buf.toByteArray();
            short[] s = new short[all.length / 2];
            for (int i = 0; i < s.length; i++) s[i] = (short) ((all[2 * i] & 0xFF) | (all[2 * i + 1] << 8));
            if (rate == Synth.RATE) return s;
            int out = (int) ((long) s.length * rate / Synth.RATE);
            short[] r = new short[out];
            for (int i = 0; i < out; i++) {
                double at = i * (double) Synth.RATE / rate;
                int k = (int) at;
                double f = at - k;
                int a = s[Math.min(k, s.length - 1)], c = s[Math.min(k + 1, s.length - 1)];
                r[i] = (short) (a + (c - a) * f);
            }
            return r;
        } catch (Exception e) {
            return null;
        }
    }
}
