package com.vivet.speedrun;

import net.minecraft.SharedConstants;

public final class GameVersion {
    public static final String BUILT_FOR = "26.4.1";

    public static final int BUILT_PROTOCOL = 779;

    private static final int[] LINE = {778, 779};

    private GameVersion() {
    }

    public static int running() {
        return SharedConstants.getCurrentVersion().protocolVersion();
    }

    public static boolean onLine(int protocol) {
        for (int one : LINE) {
            if (one == protocol) return true;
        }
        return false;
    }

    public static boolean sameWire(int a, int b) {
        return a == b || (onLine(a) && onLine(b));
    }

    public static boolean bridged() {
        int running = running();
        return running != BUILT_PROTOCOL && onLine(running);
    }

    public static String name() {
        return onLine(running()) ? BUILT_FOR : SharedConstants.getCurrentVersion().name();
    }
}
