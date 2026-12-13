package com.instantaxtion.zombiesandbox;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * ((1.0) The few sounds that are recordings rather than made in code (fire, rain, a helicopter's rotor, engines, night
 * insects, a boat's motor: all CC0, from OpenGameArt - see CREDITS.md), unpacked from their Ogg files into the
 * mixer's 16-bit mono at its rate. They're the things synthesis did worst.
 */
final class Recorded {
    private Recorded() {
    }

    /** The sound in res/raw as samples at {@code rate}, mono; null if it can't be read. */
    static short[] decode(Context ctx, int resId, int rate) {
        MediaExtractor ex = new MediaExtractor();
        MediaCodec codec = null;
        try {
            AssetFileDescriptor afd = ctx.getResources().openRawResourceFd(resId);
            try {
                ex.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            } finally {
                afd.close();
            }
            if (ex.getTrackCount() < 1) return null;
            MediaFormat fmt = ex.getTrackFormat(0);
            String mime = fmt.getString(MediaFormat.KEY_MIME);
            ex.selectTrack(0);
            codec = MediaCodec.createDecoderByType(mime);
            codec.configure(fmt, null, null, 0);
            codec.start();
            int srcRate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE), channels = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
            short[] pcm = new short[1 << 16];
            int n = 0;
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            boolean inDone = false;
            for (int guard = 0; guard < 100000; guard++) {
                if (!inDone) {
                    int in = codec.dequeueInputBuffer(10000);
                    if (in >= 0) {
                        ByteBuffer b = codec.getInputBuffers()[in];
                        b.clear();
                        int size = ex.readSampleData(b, 0);
                        if (size < 0) {
                            codec.queueInputBuffer(in, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            inDone = true;
                        } else {
                            codec.queueInputBuffer(in, 0, size, ex.getSampleTime(), 0);
                            ex.advance();
                        }
                    }
                }
                int out = codec.dequeueOutputBuffer(info, 10000);
                if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    MediaFormat of = codec.getOutputFormat();
                    srcRate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    channels = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                } else if (out >= 0) {
                    ByteBuffer b = codec.getOutputBuffers()[out];
                    b.position(info.offset);
                    b.limit(info.offset + info.size);
                    java.nio.ShortBuffer sb = b.order(ByteOrder.nativeOrder()).asShortBuffer();
                    int frames = sb.remaining() / Math.max(1, channels);
                    if (n + frames > pcm.length) pcm = java.util.Arrays.copyOf(pcm, Math.max(pcm.length * 2, n + frames));
                    for (int f = 0; f < frames; f++) {
                        int sum = 0;
                        for (int ch = 0; ch < channels; ch++) sum += sb.get();
                        pcm[n++] = (short) (sum / channels);
                    }
                    codec.releaseOutputBuffer(out, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                }
            }
            if (n < 100) return null;
            if (srcRate == rate) return java.util.Arrays.copyOf(pcm, n);
            // (Made at the mixer's rate already; this is only in case the decoder hands back another.)
            int m = (int) ((long) n * rate / srcRate);
            short[] o = new short[m];
            for (int i = 0; i < m; i++) {
                double p = (double) i * srcRate / rate;
                int a = (int) p;
                double f = p - a;
                int s0 = pcm[Math.min(n - 1, a)], s1 = pcm[Math.min(n - 1, a + 1)];
                o[i] = (short) (s0 + (s1 - s0) * f);
            }
            return o;
        } catch (Exception e) {
            return null;
        } finally {
            if (codec != null) {
                try {
                    codec.stop();
                } catch (Exception ignored) {
                }
                codec.release();
            }
            ex.release();
        }
    }
}
