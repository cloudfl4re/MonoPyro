package dev.cloudfl4re.monopyro;

import dev.cloudfl4re.monopyro.audio.StageSounds;
import dev.cloudfl4re.monopyro.block.StageBlocks;
import dev.cloudfl4re.monopyro.command.StageCommands;
import dev.cloudfl4re.monopyro.net.Network;
import dev.cloudfl4re.monopyro.server.Stages;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(MonoPyro.ID)
public final class MonoPyro {
    public static final String ID = "monopyro";

    public MonoPyro(IEventBus bus) {
        StageBlocks.register(bus);
        StageSounds.register(bus);
        bus.addListener(Network::register);
        NeoForge.EVENT_BUS.addListener(StageCommands::register);
        NeoForge.EVENT_BUS.addListener(Stages::afterTick);
        NeoForge.EVENT_BUS.addListener(Stages::unload);
        NeoForge.EVENT_BUS.addListener(Stages::logout);
        NeoForge.EVENT_BUS.addListener(Stages::changeDimension);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
