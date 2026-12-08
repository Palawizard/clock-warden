package fr.palawi.clockwarden.mc;

import fr.palawi.clockwarden.core.ModInfo;

/** State shared by the loader entry points and the mixins of every band. */
public final class ClockWardenMod {
    private static volatile String version = "unknown";

    private ClockWardenMod() {}

    public static void init(String modVersion) {
        if (modVersion == null || modVersion.isBlank()) {
            throw new IllegalArgumentException("The loader gave no version for " + ModInfo.MOD_ID + ".");
        }
        version = modVersion;
    }

    public static String version() {
        return version;
    }
}
