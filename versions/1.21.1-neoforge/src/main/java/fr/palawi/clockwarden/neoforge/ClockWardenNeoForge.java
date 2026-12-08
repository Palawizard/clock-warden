package fr.palawi.clockwarden.neoforge;

import fr.palawi.clockwarden.core.ModInfo;
import fr.palawi.clockwarden.mc.ClockWardenMod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ModInfo.MOD_ID)
public final class ClockWardenNeoForge {
    private static final Logger LOGGER = LoggerFactory.getLogger(ModInfo.MOD_ID);

    public ClockWardenNeoForge(ModContainer container) {
        ClockWardenMod.init(container.getModInfo().getVersion().toString());
        LOGGER.info(ModInfo.loadedLine("neoforge", "1.21-1.21.4"));
    }
}
