package com.instantaxtion.zombiesandbox;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/**
 * ((1.9.5) A few helper threads for the simulation's long passes over everyone that only read people and write arrays
 * of their own (who's in which square of the grid, and so on). On the biggest maps those passes are mostly the processor
 * waiting on memory, eighty thousand people a time, and a phone has eight cores: shared out, each part waits at the same
 * time. Nothing that changes people, or rolls dice, is ever run here, so the game plays out exactly the same.)
 */
final class Workers {
    /** A pass over 0..n split into parts: range(from, to) for each, on whichever thread. */
    abstract static class Job {
        abstract void range(int from, int to);
    }

    /** Below this many, one thread is quicker than handing out the parts. */
    static final int MIN_SPLIT = 12000;
    /** Helper threads beside the simulation's own: up to three (a phone's big cores are four). */
    static final int HELPERS = Math.max(0, Math.min(3, Runtime.getRuntime().availableProcessors() - 2));
    /** For comparing: false runs every pass on the simulation's thread. */
    static volatile boolean enabled = true;

    private static ExecutorService pool;

    private Workers() {
    }

    private static synchronized ExecutorService pool() {
        if (pool == null) {
            pool = Executors.newFixedThreadPool(HELPERS, new ThreadFactory() {
                private int made;

                @Override
                public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "sim-helper-" + (made++));
                    t.setDaemon(true);
                    return t;
                }
            });
        }
        return pool;
    }

    /** How many parts a pass over n is split into (at most HELPERS + 1). */
    static int parts(int n) {
        return enabled && n >= MIN_SPLIT ? HELPERS + 1 : 1;
    }

    /** Which part (0 up) the range starting at from is, in a pass over n: for keeping each part's results apart. */
    static int partOf(int from, int n) {
        int parts = parts(n);
        return parts <= 1 ? 0 : from / ((n + parts - 1) / parts);
    }

    /** Runs job over 0..n, in parts on the helpers and this thread, and returns when every part is done. */
    static void run(int n, final Job job) {
        int parts = parts(n);
        if (parts <= 1) {
            job.range(0, n);
            return;
        }
        final int per = (n + parts - 1) / parts;
        final CountDownLatch done = new CountDownLatch(parts - 1);
        final Throwable[] failed = new Throwable[1];
        ExecutorService p = pool();
        for (int k = 1; k < parts; k++) {
            final int from = k * per, to = Math.min(n, from + per);
            p.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (from < to) job.range(from, to);
                    } catch (Throwable t) {
                        failed[0] = t;
                    } finally {
                        done.countDown();
                    }
                }
            });
        }
        job.range(0, Math.min(n, per));
        try {
            done.await();
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
        if (failed[0] instanceof RuntimeException) throw (RuntimeException) failed[0];
        if (failed[0] instanceof Error) throw (Error) failed[0];
    }
}
