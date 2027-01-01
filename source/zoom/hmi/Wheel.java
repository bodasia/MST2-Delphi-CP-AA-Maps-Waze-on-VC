package aanav;

import java.io.FileOutputStream;

/** Observer only. The original navigation service has already handled the call. */
public final class Wheel implements Runnable {
    private static Wheel instance;
    private final String path;
    private int plus, minus, repeat, remaining;
    private boolean running;
    private long nextRepeat;

    Wheel(String file) { path = file; publish(); }

    public static synchronized void init() {
        try {
            if (instance == null) instance = new Wheel("/dev/shmem/mst2-eu-zoom");
        } catch (Throwable ignored) { }
    }

    public static synchronized void observe(int steps) {
        try {
            init();
            if (instance != null) instance.accept(steps);
        } catch (Throwable ignored) { }
    }

    synchronized void accept(int steps) {
        repeat = 0;
        if (steps == 127 || steps == -128) {
            repeat = steps > 0 ? 1 : -1;
            remaining = 7;
            nextRepeat = System.currentTimeMillis() + 250;
            step(repeat);
            if (!running) {
                Thread thread = new Thread(this, "aanav-wheel");
                thread.setDaemon(true);
                thread.start();
                running = true;
            }
        } else if (steps == 1 || steps == -1) step(steps);
    }

    public void run() {
        try {
            for (;;) {
                long wait;
                synchronized (this) { wait = nextRepeat - System.currentTimeMillis(); }
                if (wait > 0) Thread.sleep(Math.min(wait, 250L));
                synchronized (this) {
                    if (repeat == 0 || remaining == 0) { running = false; return; }
                    long now = System.currentTimeMillis();
                    if (nextRepeat - now > 250) { running = false; repeat = 0; return; }
                    if (now < nextRepeat) continue;
                    nextRepeat = now + 250;
                    --remaining;
                    step(repeat);
                }
            }
        } catch (Throwable ignored) {
            synchronized (this) { running = false; repeat = 0; }
        }
    }

    private void step(int direction) {
        if (direction > 0) plus = (plus + 1) % 100000000;
        else minus = (minus + 1) % 100000000;
        publish();
    }

    private void publish() {
        try {
            String a = "00000000" + plus, b = "00000000" + minus;
            String line = a.substring(a.length()-8) + " " + b.substring(b.length()-8) + "\n";
            FileOutputStream out = new FileOutputStream(path);
            try { out.write(line.getBytes("US-ASCII")); } finally { out.close(); }
        } catch (Throwable ignored) { }
    }
}
