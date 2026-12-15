package antan.cobblemonchisel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public final class Effects {
    private Effects() {
    }

    public static void chisel(Level level, BlockPos pos, StatueData data) {
        if (!ChiselConfig.current().effects || !(level instanceof ServerLevel server)) {
            return;
        }
        AABB box = Footprint.box(data);
        double x = pos.getX() + 0.5 + data.offsetX();
        double y = pos.getY() + data.offsetY() + box.getYsize() / 2;
        double z = pos.getZ() + 0.5 + data.offsetZ();
        double spread = Math.min(box.getXsize() / 2, 3.0);
        double rise = Math.min(box.getYsize() / 3, 3.0);
        int count = (int) Math.min(20 + box.getYsize() * 8, 120);
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), x, y, z, count, spread, rise, spread, 0.05);
        server.sendParticles(ParticleTypes.CRIT, x, y, z, count / 3, spread, rise, spread, 0.1);
        server.playSound(null, pos, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 1f, 1f);
    }
}
