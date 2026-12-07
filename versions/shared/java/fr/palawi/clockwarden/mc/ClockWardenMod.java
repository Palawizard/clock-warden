package fr.palawi.clockwarden.mc;

/** State shared by the loader entry points and the mixins of every band. */
public final class ClockWardenMod {
    private static volatile String version = "unknown";

    private ClockWardenMod() {}

    public static void init(String modVersion) {
        if (modVersion != null && !modVersion.isBlank()) {
            version = modVersion;
        }
    }

    public static String version() {
        return version;
    }
}
