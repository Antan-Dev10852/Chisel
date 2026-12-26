package antan.cobblemonchisel;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import java.util.List;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ChiselItem extends Item {
    public ChiselItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (player == null || !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        StatueBlockEntity statue = Permissions.coreAt(level, context.getClickedPos());
        if (statue == null) {
            return InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = context.getItemInHand();
        ChiselConfig config = ChiselConfig.current();
        if (config.creativeOnlyCreate && !player.isCreative()) {
            StatueActions.message(serverPlayer, "creative");
            return InteractionResult.CONSUME;
        }
        StatueData copied = stack.get(Content.STATUE_DATA.get());
        if (copied == null) {
            stack.set(Content.STATUE_DATA.get(), statue.itemData());
            StatueActions.message(serverPlayer, "copied");
        } else if (StatueActions.apply(serverPlayer, statue, copied.turned(statue.facing()).sanitized(config), true)) {
            StatueActions.message(serverPlayer, "pasted");
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (stack.has(Content.STATUE_DATA.get())) {
            tooltip.add(Component.translatable("tooltip.cobblemonchisel.holding").withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown() && stack.has(Content.STATUE_DATA.get())) {
                stack.remove(Content.STATUE_DATA.get());
                StatueActions.message(serverPlayer, "cleared");
            } else {
                ServerNetworking.open(serverPlayer, null);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
