package antan.cobblemonchisel.neoforge.client;

import antan.cobblemonchisel.ChiselConfig;
import antan.cobblemonchisel.Content;
import antan.cobblemonchisel.client.ClientHooks;
import antan.cobblemonchisel.client.GhostPreview;
import antan.cobblemonchisel.client.RotateKey;
import antan.cobblemonchisel.client.StatueBlockRenderer;
import antan.cobblemonchisel.client.StatueWorldRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class CobblemonChiselNeoForgeClient {
    private CobblemonChiselNeoForgeClient() {
    }

    public static void init(IEventBus modBus) {
        ClientHooks.init();
        modBus.addListener(CobblemonChiselNeoForgeClient::registerKeys);
        modBus.addListener(CobblemonChiselNeoForgeClient::registerRenderers);
        modBus.addListener(CobblemonChiselNeoForgeClient::registerExtensions);
        NeoForge.EVENT_BUS.addListener(CobblemonChiselNeoForgeClient::onTick);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ChiselConfig.unsync());
        NeoForge.EVENT_BUS.addListener(CobblemonChiselNeoForgeClient::onRenderStage);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(RotateKey.KEY);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        if ("block_entity".equals(ChiselConfig.current().renderMode)) {
            event.registerBlockEntityRenderer(Content.STATUE_ENTITY.get(), context -> new StatueBlockRenderer());
        }
    }

    private static void registerExtensions(RegisterClientExtensionsEvent event) {
        BlockEntityWithoutLevelRenderer renderer = new StatueItemRenderer();
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return renderer;
            }
        }, Content.STATUE_ITEM.get());
    }

    private static void onTick(ClientTickEvent.Post event) {
        RotateKey.tick(Minecraft.getInstance());
    }

    private static void onRenderStage(RenderLevelStageEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (!(client.level instanceof ClientLevel level)) {
            return;
        }
        var camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = client.renderBuffers().bufferSource();
        String mode = ChiselConfig.current().renderMode;
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            GhostPreview.render(level, event.getPoseStack(), buffers, camera);
            buffers.endBatch();
            if ("world".equals(mode)) {
                StatueWorldRenderer.renderAll(level, event.getPoseStack(), camera, event.getPartialTick().getGameTimeDeltaPartialTick(false), buffers, true);
            }
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS && "late".equals(mode)) {
            StatueWorldRenderer.renderAll(level, event.getPoseStack(), camera, event.getPartialTick().getGameTimeDeltaPartialTick(false), buffers, true);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            StatueWorldRenderer.report(camera);
        }
    }
}
