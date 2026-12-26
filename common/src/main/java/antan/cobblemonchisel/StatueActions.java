package antan.cobblemonchisel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class StatueActions {
    private record Snapshot(ResourceKey<Level> dimension, BlockPos pos, StatueData data) {
    }

    private static final Map<UUID, Snapshot> UNDO = new HashMap<>();

    private StatueActions() {
    }

    public static void message(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("message.cobblemonchisel." + key, args), true);
    }

    public static boolean allowed(StatueData data) {
        var species = data.resolveSpecies();
        return species != null && species.getImplemented() && !ChiselConfig.current().speciesBlacklist.contains(data.species());
    }

    private static int cost(StatueData data) {
        return (int) Math.ceil(ChiselConfig.current().costPerStatue * (double) data.scale() * data.scale());
    }

    public static boolean charge(ServerPlayer player, StatueData before, StatueData after) {
        if (player.isCreative()) {
            return true;
        }
        int needed = cost(after) - (before == null ? 0 : cost(before));
        if (needed <= 0) {
            return true;
        }
        ResourceLocation id = ResourceLocation.tryParse(ChiselConfig.current().costItem);
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            message(player, "bad_cost_item");
            return false;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        if (player.getInventory().countItem(item) < needed) {
            message(player, "no_material", needed, item.getDescription());
            return false;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (needed > 0 && stack.is(item)) {
                int taken = Math.min(needed, stack.getCount());
                stack.shrink(taken);
                needed -= taken;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (needed > 0 && stack.is(item)) {
                int taken = Math.min(needed, stack.getCount());
                stack.shrink(taken);
                needed -= taken;
            }
        }
        return true;
    }

    public static boolean apply(ServerPlayer player, StatueBlockEntity statue, StatueData data, boolean remember) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = statue.getBlockPos();
        if (!level.mayInteract(player, pos) || !Permissions.canModify(player, statue)) {
            message(player, "not_owner");
            return false;
        }
        if (!allowed(data)) {
            message(player, "unknown_species");
            return false;
        }
        if (!Footprint.fits(level, pos, data)) {
            message(player, "no_space");
            return false;
        }
        if (Footprint.protectedFrom(player, level, pos, data)) {
            message(player, "protected");
            return false;
        }
        if (Footprint.obstructed(level, pos, data)) {
            message(player, "obstructed");
            return false;
        }
        StatueData before = statue.data();
        if (!charge(player, before, data)) {
            return false;
        }
        if (remember) {
            UNDO.put(player.getUUID(), new Snapshot(level.dimension(), pos.immutable(), before));
        }
        Footprint.moveAside(level, pos, data);
        statue.update(data);
        statue.refreshParts();
        Effects.chisel(level, pos, data);
        return true;
    }

    public static boolean undo(ServerPlayer player) {
        Snapshot snapshot = UNDO.get(player.getUUID());
        ServerLevel level = player.serverLevel();
        if (snapshot == null || !snapshot.dimension().equals(level.dimension()) || !level.isLoaded(snapshot.pos())
            || !(level.getBlockEntity(snapshot.pos()) instanceof StatueBlockEntity statue)) {
            message(player, "nothing_undo");
            return false;
        }
        boolean done = apply(player, statue, snapshot.data().sanitized(ChiselConfig.current()), true);
        if (done) {
            message(player, "undone");
        }
        return done;
    }
}
