package dev.cloudfl4re.monopyro.console;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

@Mod(value = "monopyro_console", dist = Dist.CLIENT)
public final class MonoPyroConsole {
    public MonoPyroConsole(IEventBus bus) {
        if (ModList.get().isLoaded("monopyro")) new ConsoleEvents(bus);
    }
}
