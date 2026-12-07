package fr.palawi.clockwarden.forge;

import fr.palawi.clockwarden.core.ModInfo;
import fr.palawi.clockwarden.mc.ClockWardenMod;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ModInfo.MOD_ID)
public final class ClockWardenForge {
    private static final Logger LOGGER = LoggerFactory.getLogger(ModInfo.MOD_ID);

    public ClockWardenForge() {
        String version = ModList.get()
                .getModContainerById(ModInfo.MOD_ID)
                .map(mod -> mod.getModInfo().getVersion().toString())
                .orElseThrow(() -> new IllegalStateException("No mod container for " + ModInfo.MOD_ID + "."));
        ClockWardenMod.init(version);
        LOGGER.info(ModInfo.loadedLine("forge", "1.20-1.20.1"));
    }
}
