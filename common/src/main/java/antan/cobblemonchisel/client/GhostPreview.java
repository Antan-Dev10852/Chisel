package antan.cobblemonchisel.client;

import antan.cobblemonchisel.AirPlacement;
import antan.cobblemonchisel.ChiselConfig;
import antan.cobblemonchisel.Content;
import antan.cobblemonchisel.Facing;
import antan.cobblemonchisel.Footprint;
import antan.cobblemonchisel.StatueData;
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class GhostPreview {
    private static FloatingState state = new FloatingState();
    private static StatueData last;

    private GhostPreview() {
    }

    public static void render(ClientLevel level, PoseStack poses, MultiBufferSource consumers, Vec3 camera) {
        ChiselConfig config = ChiselConfig.current();
        if (!config.ghostPreview) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(Content.STATUE_ITEM.get())) {
            return;
        }
        StatueData stored = stack.get(Content.STATUE_DATA.get());
        HitResult target = client.hitResult;
        if (stored == null || target == null) {
            return;
        }
        BlockHitResult hit;
        if (target.getType() == HitResult.Type.BLOCK) {
            hit = (BlockHitResult) target;
        } else if (target.getType() == HitResult.Type.MISS && config.airPlacement) {
            hit = AirPlacement.target(player);
        } else {
            return;
        }
        StatueData data = stored.turned(Facing.of(player));
        BlockPlaceContext placement = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit);
        BlockPos pos = placement.getClickedPos();
        boolean valid = placement.canPlace() && Footprint.fits(level, pos, data) && !Footprint.obstructed(level, pos, data);
        if (!data.equals(last)) {
            last = data;
            state = new FloatingState();
        }
        int alpha = (int) (Math.max(0.1f, Math.min(1f, config.ghostOpacity)) * 254);
        int tint = (alpha << 24) | (valid ? 0xFFFFFF : 0xFF5050);
        poses.pushPose();
        poses.translate(pos.getX() + 0.5 + data.offsetX() - camera.x, pos.getY() + data.offsetY() - camera.y, pos.getZ() + 0.5 + data.offsetZ() - camera.z);
        int light = LevelRenderer.getLightColor(level, pos);
        StatueModelRenderer.renderStatue(data, state, data.frame(), poses, consumers, light, tint);
        poses.popPose();
    }
}
