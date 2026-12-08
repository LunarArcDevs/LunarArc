package io.lunararcdevs.lunararc.launcher;

import java.lang.instrument.Instrumentation;

public final class LauncherAgentEntry {

    private LauncherAgentEntry() {
    }

    public static void agentmain(String args, Instrumentation inst) throws Exception {
        if ((int) Float.parseFloat(System.getProperty("java.class.version")) < 65) return;
        Class.forName("io.lunararcdevs.lunararc.launcher.LunarArcAgent")
                .getMethod("agentmain", String.class, Instrumentation.class)
                .invoke(null, args, inst);
    }
}
