package antan.cobblemonchisel.fabric;

import antan.cobblemonchisel.ChiselCommands;
import antan.cobblemonchisel.CobblemonChisel;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import antan.cobblemonchisel.Permissions;
import antan.cobblemonchisel.Platform;
import antan.cobblemonchisel.ServerNetworking;
import antan.cobblemonchisel.network.ConfigDataPayload;
import antan.cobblemonchisel.network.ConfigUpdatePayload;
import antan.cobblemonchisel.network.ConfirmPayload;
import antan.cobblemonchisel.network.OpenPayload;
import antan.cobblemonchisel.network.RequestConfigPayload;
import antan.cobblemonchisel.network.RotatePayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class CobblemonChiselFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Platform.set(new FabricPlatform());
        CobblemonChisel.init();

        PayloadTypeRegistry.playS2C().register(OpenPayload.TYPE, OpenPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ConfigDataPayload.TYPE, ConfigDataPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ConfirmPayload.TYPE, ConfirmPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RotatePayload.TYPE, RotatePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(RequestConfigPayload.TYPE, RequestConfigPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ConfigUpdatePayload.TYPE, ConfigUpdatePayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(RequestConfigPayload.TYPE, (payload, context) -> ServerNetworking.onConfigRequest(context.player()));
        ServerPlayNetworking.registerGlobalReceiver(ConfigUpdatePayload.TYPE, (payload, context) -> ServerNetworking.onConfigUpdate(context.player(), payload));
        ServerPlayNetworking.registerGlobalReceiver(RotatePayload.TYPE, (payload, context) -> ServerNetworking.onRotate(context.player(), payload));
        ServerPlayNetworking.registerGlobalReceiver(ConfirmPayload.TYPE, (payload, context) -> ServerNetworking.onConfirm(context.player(), payload));

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ServerNetworking.sendConfig(handler.getPlayer()));
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> ChiselCommands.register(dispatcher));

        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> Permissions.canBreak(level, player, pos));
    }
}
