package antan.cobblemonchisel.fabric.client;

import antan.cobblemonchisel.ChiselConfig;
import antan.cobblemonchisel.Content;
import antan.cobblemonchisel.client.ClientHooks;
import antan.cobblemonchisel.client.GhostPreview;
import antan.cobblemonchisel.client.RotateKey;
import antan.cobblemonchisel.client.StatueBlockRenderer;
import antan.cobblemonchisel.client.StatueWorldRenderer;
import antan.cobblemonchisel.network.ConfigDataPayload;
import antan.cobblemonchisel.network.OpenPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class CobblemonChiselFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientHooks.init();

        KeyBindingHelper.registerKeyBinding(RotateKey.KEY);
        ClientTickEvents.END_CLIENT_TICK.register(RotateKey::tick);

        BuiltinItemRendererRegistry.INSTANCE.register(
            Content.STATUE_ITEM.get(),
            (stack, mode, poses, consumers, light, overlay) -> ClientHooks.renderStatueItem(stack, poses, consumers, light)
        );

        ClientPlayNetworking.registerGlobalReceiver(ConfigDataPayload.TYPE, (payload, context) -> ClientHooks.onConfigData(payload));
        ClientPlayNetworking.registerGlobalReceiver(OpenPayload.TYPE, (payload, context) -> ClientHooks.onOpen(payload));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ChiselConfig.unsync());
        WorldRenderEvents.AFTER_ENTITIES.register(CobblemonChiselFabricClient::afterEntities);
        switch (ChiselConfig.current().renderMode) {
            case "block_entity" -> BlockEntityRenderers.register(Content.STATUE_ENTITY.get(), context -> new StatueBlockRenderer());
            case "late" -> WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> renderStatues(context, true));
            default -> WorldRenderEvents.AFTER_ENTITIES.register(context -> renderStatues(context, false));
        }
        WorldRenderEvents.END.register(context -> StatueWorldRenderer.report(context.camera().getPosition()));
    }

    private static void afterEntities(WorldRenderContext context) {
        if (context.matrixStack() == null || context.consumers() == null) {
            return;
        }
        GhostPreview.render(context.world(), context.matrixStack(), context.consumers(), context.camera().getPosition());
    }

    private static void renderStatues(WorldRenderContext context, boolean flush) {
        if (context.matrixStack() == null) {
            return;
        }
        var consumers = flush ? net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource() : context.consumers();
        if (consumers == null) {
            return;
        }
        float tickDelta = context.tickCounter().getGameTimeDeltaPartialTick(false);
        StatueWorldRenderer.renderAll(context.world(), context.matrixStack(), context.camera().getPosition(), tickDelta, consumers, flush);
    }
}
