package antan.cobblemonchisel.neoforge;

import antan.cobblemonchisel.ChiselCommands;
import antan.cobblemonchisel.CobblemonChisel;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import antan.cobblemonchisel.Permissions;
import antan.cobblemonchisel.Platform;
import antan.cobblemonchisel.ServerNetworking;
import antan.cobblemonchisel.client.ClientHooks;
import antan.cobblemonchisel.network.ConfigDataPayload;
import antan.cobblemonchisel.network.ConfigUpdatePayload;
import antan.cobblemonchisel.network.ConfirmPayload;
import antan.cobblemonchisel.network.OpenPayload;
import antan.cobblemonchisel.network.RequestConfigPayload;
import antan.cobblemonchisel.network.RotatePayload;
import antan.cobblemonchisel.neoforge.client.CobblemonChiselNeoForgeClient;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod(CobblemonChisel.MOD_ID)
public final class CobblemonChiselNeoForge {
    public CobblemonChiselNeoForge(IEventBus modBus) {
        Platform.set(new NeoForgePlatform(modBus));
        CobblemonChisel.init();
        modBus.addListener(this::registerPayloads);
        NeoForge.EVENT_BUS.addListener(this::onBlockBreak);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> ChiselCommands.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                ServerNetworking.sendConfig(player);
            }
        });
        if (FMLEnvironment.dist == Dist.CLIENT) {
            CobblemonChiselNeoForgeClient.init(modBus);
        }
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(OpenPayload.TYPE, OpenPayload.CODEC, (payload, context) -> ClientHooks.onOpen(payload));
        registrar.playToClient(ConfigDataPayload.TYPE, ConfigDataPayload.CODEC, (payload, context) -> ClientHooks.onConfigData(payload));
        registrar.playToServer(ConfirmPayload.TYPE, ConfirmPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                ServerNetworking.onConfirm(player, payload);
            }
        });
        registrar.playToServer(RotatePayload.TYPE, RotatePayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                ServerNetworking.onRotate(player, payload);
            }
        });
        registrar.playToServer(RequestConfigPayload.TYPE, RequestConfigPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                ServerNetworking.onConfigRequest(player);
            }
        });
        registrar.playToServer(ConfigUpdatePayload.TYPE, ConfigUpdatePayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                ServerNetworking.onConfigUpdate(player, payload);
            }
        });
    }

    private void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof Level level && !Permissions.canBreak(level, event.getPlayer(), event.getPos())) {
            event.setCanceled(true);
        }
    }
}
