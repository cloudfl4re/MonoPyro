package dev.cloudfl4re.monopyro.client;

import dev.cloudfl4re.monopyro.MonoPyro;
import dev.cloudfl4re.monopyro.api.DeviceKind;
import dev.cloudfl4re.monopyro.net.ClientChannels;
import dev.cloudfl4re.monopyro.net.CueBatch;
import dev.cloudfl4re.monopyro.net.Shot;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

@Mod(value = MonoPyro.ID, dist = Dist.CLIENT)
public final class PyroClient {
    private static final int MAX_ACTIVE = 256;
    private final ArrayDeque<CueBatch> waiting = new ArrayDeque<>();
    private final List<Sequence> active = new ArrayList<>();
    private final ParticleBudget budget = new ParticleBudget();
    private final PyroPool pool = new PyroPool(budget);
    private boolean prewarmed;

    public PyroClient(IEventBus bus) {
        ClientChannels.registerEffects(this::accept);
        bus.addListener(this::shaders);
        bus.addListener(this::resources);
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::render);
        NeoForge.EVENT_BUS.addListener(this::unload);
        NeoForge.EVENT_BUS.addListener(this::quit);
    }

    private void shaders(RegisterShadersEvent event) {
        try {
            PyroShaders.register(event);
            PyroRenderer.invalidatePipeline();
            prewarmed = false;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void resources(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            clearState();
            PyroGpuCache.invalidateTextures();
            PyroRenderer.invalidatePipeline();
            prewarmed = false;
        });
    }

    private void accept(CueBatch batch) {
        var level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(batch.dimension())) return;
        if (waiting.size() >= 32) waiting.removeFirst();
        waiting.addLast(batch);
    }

    private void start(Minecraft mc, Shot shot, int live) {
        double dist = mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(shot.origin());
        int detail = dist <= 48 * 48 ? 2 : dist <= 96 * 96 ? 1 : 0;
        if (live > 9500 || active.size() > 96) detail = 0;
        if (active.size() == MAX_ACTIVE) retire();
        active.add(switch (shot.kind()) {
            case FLAME -> new FlameSequence(shot, detail, pool);
            case FIREWORK -> new FireworkSequence(shot, detail, pool);
            case SMOKE -> new SmokeSequence(shot, detail, pool);
        });
    }

    private void retire() {
        for (int i = 0; i < active.size(); i++) {
            if (active.get(i).shot.kind() != DeviceKind.FIREWORK) {
                active.remove(i);
                return;
            }
        }
        active.remove(0);
    }

    private void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        if (!prewarmed) {
            prewarmed = true;
            PyroGpuCache.prewarm();
        }
        pool.tick();
        long now = mc.level.getGameTime();
        int live = pool.liveCount();
        budget.begin(live);
        while (!waiting.isEmpty() && waiting.peekFirst().start() <= now) {
            var cue = waiting.removeFirst();
            if (cue.dimension().equals(mc.level.dimension().location())) {
                for (Shot shot : cue.shots()) start(mc, shot, live);
            }
        }
        active.removeIf(sequence -> !sequence.advance());
    }

    private void render(RenderLevelStageEvent event) {
        PyroRenderer.render(event, pool);
    }

    private void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) clearAll();
    }

    private void quit(ClientPlayerNetworkEvent.LoggingOut event) {
        clearAll();
    }

    private void clearState() {
        waiting.clear();
        active.clear();
        pool.clear();
    }

    private void clearAll() {
        clearState();
        PyroGpuCache.clear();
        PyroRenderer.invalidatePipeline();
        prewarmed = false;
    }
}
