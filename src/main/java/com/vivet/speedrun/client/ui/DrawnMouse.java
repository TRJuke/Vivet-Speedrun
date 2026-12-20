package com.vivet.speedrun.client.ui;

public final class DrawnMouse {
    private static boolean active;
    private static int x;
    private static int y;

    private DrawnMouse() {
    }

    public static void during(int atX, int atY, Runnable drawing) {
        boolean wasActive = active;
        int wasX = x;
        int wasY = y;
        active = true;
        x = atX;
        y = atY;
        try {
            drawing.run();
        } finally {
            active = wasActive;
            x = wasX;
            y = wasY;
        }
    }

    public static boolean active() {
        return active;
    }

    public static int x() {
        return x;
    }

    public static int y() {
        return y;
    }
}
