package antan.cobblemonchisel.client;

import antan.cobblemonchisel.StatueBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;

public class StatueBlockRenderer implements BlockEntityRenderer<StatueBlockEntity> {
    @Override
    public void render(StatueBlockEntity entity, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        StatueWorldRenderer.draw(entity, partialTick, poses, buffers, light);
    }

    @Override
    public boolean shouldRenderOffScreen(StatueBlockEntity entity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 1024;
    }
}
