package antan.cobblemonchisel;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;

public final class Permissions {
    private Permissions() {
    }

    public static boolean canModify(Player player, StatueBlockEntity statue) {
        ChiselConfig config = ChiselConfig.current();
        if (!player.mayBuild()) {
            return false;
        }
        if (!config.ownerOnly || player.hasPermissions(config.operatorLevel)) {
            return true;
        }
        return player.getUUID().equals(statue.owner());
    }

    public static StatueBlockEntity coreAt(BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof StatueBlockEntity statue) {
            return statue;
        }
        if (level.getBlockEntity(pos) instanceof StatuePartBlockEntity part && level.getBlockEntity(part.core()) instanceof StatueBlockEntity statue) {
            return statue;
        }
        return null;
    }

    public static boolean canBreak(Level level, Player player, BlockPos pos) {
        if (level.isClientSide()) {
            return true;
        }
        StatueBlockEntity statue = coreAt(level, pos);
        if (statue == null) {
            return true;
        }
        return (!ChiselConfig.current().creativeOnlyBreak || player.isCreative()) && canModify(player, statue);
    }
}
