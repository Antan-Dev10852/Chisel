package antan.cobblemonchisel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class AirPlacement {
    private AirPlacement() {
    }

    public static BlockHitResult target(Player player) {
        Vec3 point = player.getEyePosition().add(player.getLookAngle().scale(player.blockInteractionRange()));
        BlockPos pos = BlockPos.containing(point);
        return new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
    }
}
