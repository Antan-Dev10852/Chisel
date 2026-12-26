package antan.cobblemonchisel;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.ChatFormatting;
import com.cobblemon.mod.common.pokemon.Species;

import java.util.List;
import java.util.Locale;

public class StatueItem extends BlockItem {
    public StatueItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.FAIL;
        }
        ChiselConfig config = ChiselConfig.current();
        Level level = context.getLevel();
        if (!level.isClientSide() && config.creativeOnlyPlace && !player.isCreative()) {
            player.displayClientMessage(Component.translatable("message.cobblemonchisel.creative"), true);
            return InteractionResult.FAIL;
        }
        StatueData stored = context.getItemInHand().get(Content.STATUE_DATA.get());
        if (stored == null) {
            return InteractionResult.FAIL;
        }
        float facing = Facing.of(player);
        StatueData data = stored.sanitized(config).turned(facing);
        BlockPos pos = context.getClickedPos().immutable();
        if (!level.isClientSide() && !Footprint.fits(level, pos, data)) {
            player.displayClientMessage(Component.translatable("message.cobblemonchisel.no_space"), true);
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide() && Footprint.obstructed(level, pos, data)) {
            player.displayClientMessage(Component.translatable("message.cobblemonchisel.obstructed"), true);
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide() && !StatueActions.allowed(data)) {
            player.displayClientMessage(Component.translatable("message.cobblemonchisel.unknown_species"), true);
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide() && Footprint.protectedFrom(player, level, pos, data)) {
            player.displayClientMessage(Component.translatable("message.cobblemonchisel.protected"), true);
            return InteractionResult.FAIL;
        }
        InteractionResult result = super.place(context);
        if (result.consumesAction() && !level.isClientSide()) {
            if (level.getBlockEntity(pos) instanceof StatueBlockEntity statue) {
                statue.owner(player.getUUID());
                statue.facing(facing);
                Footprint.moveAside(level, pos, data);
                statue.update(data);
                statue.refreshParts();
                Effects.chisel(level, pos, data);
            }
        }
        return result;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!ChiselConfig.current().airPlacement) {
            return InteractionResultHolder.pass(stack);
        }
        BlockHitResult hit = AirPlacement.target(player);
        if (level.isOutsideBuildHeight(hit.getBlockPos()) || !level.mayInteract(player, hit.getBlockPos()) || !player.mayBuild()) {
            return InteractionResultHolder.fail(stack);
        }
        InteractionResult result = place(new BlockPlaceContext(player, hand, stack, hit));
        return result.consumesAction() ? InteractionResultHolder.sidedSuccess(stack, level.isClientSide()) : InteractionResultHolder.fail(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        StatueData data = stack.get(Content.STATUE_DATA.get());
        Species species = data == null ? null : data.resolveSpecies();
        if (species == null) {
            return super.getName(stack);
        }
        return Component.translatable("item.cobblemonchisel.statue.named", species.getTranslatedName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        StatueData data = stack.get(Content.STATUE_DATA.get());
        if (data == null) {
            return;
        }
        tooltip.add(Component.translatable("tooltip.cobblemonchisel.scale", String.format(Locale.ROOT, "%.2f", data.scale())).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.cobblemonchisel.rotation", (int) data.yaw()).withStyle(ChatFormatting.GRAY));
        if (!data.aspects().isEmpty()) {
            tooltip.add(Component.literal(String.join(", ", data.aspects())).withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
