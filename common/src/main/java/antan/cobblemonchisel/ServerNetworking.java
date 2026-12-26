package antan.cobblemonchisel;

import antan.cobblemonchisel.network.PartyEntry;
import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import net.minecraft.server.MinecraftServer;
import java.util.ArrayList;
import java.util.List;
import antan.cobblemonchisel.network.ConfigDataPayload;
import antan.cobblemonchisel.network.ConfigUpdatePayload;
import antan.cobblemonchisel.network.ConfirmPayload;
import antan.cobblemonchisel.network.Limits;
import antan.cobblemonchisel.network.OpenPayload;
import antan.cobblemonchisel.network.RotatePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ServerNetworking {
    private ServerNetworking() {
    }

    private static boolean canEditConfig(ServerPlayer player) {
        return player.hasPermissions(Math.max(2, ChiselConfig.current().operatorLevel)) || player.server.isSingleplayerOwner(player.getGameProfile());
    }

    private static void message(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.cobblemonchisel." + key), true);
    }

    public static void onConfigRequest(ServerPlayer player) {
        Platform.get().sendToPlayer(player, new ConfigDataPayload(ChiselConfig.toJson(), canEditConfig(player), true));
    }

    public static void sendConfig(ServerPlayer player) {
        Platform.get().sendToPlayer(player, new ConfigDataPayload(ChiselConfig.toJson(), canEditConfig(player), false));
    }

    public static void broadcastConfig(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(ServerNetworking::sendConfig);
    }

    public static void onConfigUpdate(ServerPlayer player, ConfigUpdatePayload payload) {
        if (!canEditConfig(player)) {
            message(player, "config_denied");
            return;
        }
        ChiselConfig parsed = ChiselConfig.parse(payload.json());
        if (parsed != null) {
            ChiselConfig.applyFrom(parsed, ConfigSchema.serverNames());
            broadcastConfig(player.server);
            message(player, "config_saved");
        }
    }

    public static void onRotate(ServerPlayer player, RotatePayload payload) {
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(Content.STATUE_ITEM.get())) {
            return;
        }
        StatueData data = stack.get(Content.STATUE_DATA.get());
        if (data == null) {
            return;
        }
        ChiselConfig config = ChiselConfig.current();
        float step = payload.reverse() ? -config.rotationStep : config.rotationStep;
        StatueData rotated = data.withYaw(data.yaw() + step).sanitized(config);
        stack.set(Content.STATUE_DATA.get(), rotated);
        player.displayClientMessage(Component.translatable("message.cobblemonchisel.rotated", (int) rotated.yaw()), true);
    }

    public static void open(ServerPlayer player, StatueBlockEntity statue) {
        ChiselConfig config = ChiselConfig.current();
        if (config.creativeOnlyCreate && !player.isCreative()) {
            message(player, "creative");
            return;
        }
        if (statue != null && !Permissions.canModify(player, statue)) {
            message(player, "not_owner");
            return;
        }
        Limits limits = new Limits(
            config.minScale,
            config.maxScale,
            config.maxHorizontalOffset,
            config.minVerticalOffset,
            config.maxVerticalOffset,
            config.maxFrameTicks,
            config.speciesBlacklist,
            config.pedestalBlocks
        );
        BlockPos pos = statue == null ? null : statue.getBlockPos();
        StatueData data = statue == null ? StatueData.DEFAULT : statue.data();
        List<PartyEntry> party = new ArrayList<>();
        for (Pokemon pokemon : Cobblemon.INSTANCE.getStorage().getParty(player)) {
            String id = pokemon.getSpecies().getResourceIdentifier().toString();
            if (!config.speciesBlacklist.contains(id)) {
                party.add(new PartyEntry(id, List.copyOf(pokemon.getAspects())));
            }
        }
        Platform.get().sendToPlayer(player, new OpenPayload(pos, data, limits, party));
    }

    public static void onConfirm(ServerPlayer player, ConfirmPayload payload) {
        ChiselConfig config = ChiselConfig.current();
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        if (config.creativeOnlyCreate && !player.isCreative()) {
            message(player, "creative");
            return;
        }
        if (!player.getMainHandItem().is(Content.CHISEL.get()) && !player.getOffhandItem().is(Content.CHISEL.get())) {
            return;
        }
        StatueData data = payload.data().sanitized(config);
        if (!StatueActions.allowed(data)) {
            message(player, "unknown_species");
            return;
        }
        BlockPos pos = payload.pos();
        if (pos == null) {
            if (!StatueActions.charge(player, null, data)) {
                return;
            }
            player.getInventory().placeItemBackInInventory(Content.stackOf(data));
            if (config.effects) {
                player.playNotifySound(SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.PLAYERS, 1f, 1f);
            }
            message(player, "created");
            return;
        }
        ServerLevel level = player.serverLevel();
        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof StatueBlockEntity statue)) {
            return;
        }
        double reach = 16.0 + Footprint.box(statue.data()).getYsize() * 2;
        if (player.distanceToSqr(Vec3.atCenterOf(pos)) > reach * reach) {
            return;
        }
        StatueActions.apply(player, statue, data, true);
    }
}
