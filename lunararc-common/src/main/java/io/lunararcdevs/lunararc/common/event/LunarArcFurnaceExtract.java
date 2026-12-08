package io.lunararcdevs.lunararc.common.event;

import java.util.function.IntUnaryOperator;

public final class LunarArcFurnaceExtract {
    private LunarArcFurnaceExtract() {}

    private static IntUnaryOperator active;

    public static void run(IntUnaryOperator experience, Runnable award) {
        active = experience;
        try {
            award.run();
        } finally {
            active = null;
        }
    }

    public static int experience(int original) {
        return active == null ? original : active.applyAsInt(original);
    }
}
