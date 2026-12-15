package antan.cobblemonchisel;

import net.minecraft.world.entity.player.Player;

public final class Facing {
    private Facing() {
    }

    public static float of(Player player) {
        ChiselConfig config = ChiselConfig.current();
        if (!config.rotateWithPlayer) {
            return 0f;
        }
        float yaw = player.getYRot() + 180f;
        if (config.rotationSnap > 0f) {
            yaw = Math.round(yaw / config.rotationSnap) * config.rotationSnap;
        }
        return ((yaw % 360f) + 360f) % 360f;
    }
}
