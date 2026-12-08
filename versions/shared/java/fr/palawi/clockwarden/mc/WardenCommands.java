package fr.palawi.clockwarden.mc;

import com.mojang.brigadier.CommandDispatcher;
import fr.palawi.clockwarden.core.ModInfo;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** {@code /clockwarden}. Until the subcommands of the SPEC exist, it answers the mod version. */
public final class WardenCommands {
    private static final int PERMISSION_LEVEL = 2;

    private WardenCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(ModInfo.MOD_ID)
                .requires(source -> Game.allowed(source, PERMISSION_LEVEL))
                .executes(context -> {
                    String line = ModInfo.versionLine(ClockWardenMod.version());
                    context.getSource().sendSuccess(() -> Component.literal(line), false);
                    return 1;
                }));
    }
}
