package antan.cobblemonchisel;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class StatueShapes {
    private static final VoxelShape FALLBACK = Shapes.box(0.25, 0.0, 0.25, 0.75, 0.5, 0.75);

    private StatueShapes() {
    }

    static StatueBlockEntity statueOf(BlockGetter level, BlockPos pos) {
        return Permissions.coreAt(level, pos);
    }

    static VoxelShape outline(BlockGetter level, BlockPos pos) {
        StatueBlockEntity statue = statueOf(level, pos);
        if (statue == null) {
            return FALLBACK;
        }
        VoxelShape shape = Footprint.shape(statue.data(), pos.subtract(statue.getBlockPos()));
        return shape.isEmpty() && pos.equals(statue.getBlockPos()) ? FALLBACK : shape;
    }

    static VoxelShape collision(BlockGetter level, BlockPos pos) {
        if (!ChiselConfig.current().collision) {
            return Shapes.empty();
        }
        StatueBlockEntity statue = statueOf(level, pos);
        if (statue == null) {
            return Shapes.empty();
        }
        return Footprint.shape(statue.data(), pos.subtract(statue.getBlockPos()));
    }

    static InteractionResult edit(Level level, BlockPos pos, Player player) {
        if (!player.getMainHandItem().is(Content.CHISEL.get())) {
            StatueBlockEntity target = statueOf(level, pos);
            if (target == null || target.data().action().isEmpty()) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide()) {
                target.trigger();
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        StatueBlockEntity statue = statueOf(level, pos);
        if (statue == null) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            ServerNetworking.open(serverPlayer, statue);
        }
        return InteractionResult.CONSUME;
    }

    static ItemStack pick(LevelReader level, BlockPos pos) {
        StatueBlockEntity statue = statueOf(level, pos);
        return statue == null ? ItemStack.EMPTY : Content.stackOf(statue.itemData());
    }

    static void drop(Level level, StatueBlockEntity statue, Player player) {
        if (ChiselConfig.current().dropOnBreak && !player.isCreative()) {
            Block.popResource(level, statue.getBlockPos(), Content.stackOf(statue.itemData()));
        }
    }
}
