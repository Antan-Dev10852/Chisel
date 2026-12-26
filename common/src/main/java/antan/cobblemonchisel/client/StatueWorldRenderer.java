package antan.cobblemonchisel.client;

import antan.cobblemonchisel.ChiselConfig;
import antan.cobblemonchisel.CobblemonChisel;
import antan.cobblemonchisel.Footprint;
import antan.cobblemonchisel.StatueBlockEntity;
import antan.cobblemonchisel.StatueTracker;
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class StatueWorldRenderer {
    private static long lastReport;

    private StatueWorldRenderer() {
    }

    private static int limit() {
        int view = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
        int maximum = ChiselConfig.current().maxStatueDistance;
        return maximum > 0 ? Math.min(maximum, view) : view;
    }

    private static boolean inRange(StatueBlockEntity entity, Vec3 camera) {
        AABB box = Footprint.box(entity.data()).move(entity.getBlockPos().getX(), entity.getBlockPos().getY(), entity.getBlockPos().getZ());
        double reach = limit() + Math.max(box.getXsize(), box.getYsize()) + 16;
        Vec3 center = box.getCenter();
        return Math.max(Math.abs(center.x - camera.x), Math.abs(center.z - camera.z)) <= reach;
    }

    public static void draw(StatueBlockEntity entity, float tickDelta, PoseStack poses, MultiBufferSource consumers, int light) {
        Level level = entity.getLevel();
        if (level == null) {
            return;
        }
        ChiselConfig config = ChiselConfig.current();
        var data = entity.data();
        FloatingState state;
        if (entity.clientCache() instanceof FloatingState cached) {
            state = cached;
        } else {
            state = new FloatingState();
            entity.clientCache(state);
        }
        int lit = brightest(entity, light);
        float ticks;
        float left = entity.activeUntil() - level.getGameTime() - tickDelta;
        boolean active = left > 0f && left <= 60f && (data.action().equals("animate") || data.action().equals("both"));
        if (!config.animationsEnabled || data.frozen() && !active) {
            ticks = data.frame();
        } else {
            long phase = Math.floorMod(entity.getBlockPos().asLong(), 200L);
            ticks = (Math.floorMod(level.getGameTime() + phase, 24000L) + tickDelta) * config.animationSpeed;
        }
        poses.pushPose();
        double hop = active ? Math.abs(Math.sin((60f - left) / 60f * Math.PI * 2.0)) * 0.25 : 0.0;
        poses.translate(0.5 + data.offsetX(), data.offsetY() + hop, 0.5 + data.offsetZ());
        StatueModelRenderer.renderStatue(data, state, ticks, poses, consumers, lit);
        poses.popPose();
    }

    private static int brightest(StatueBlockEntity entity, int base) {
        Level level = entity.getLevel();
        if (level == null) {
            return base;
        }
        BlockPos origin = entity.getBlockPos();
        AABB box = Footprint.box(entity.data()).move(origin.getX(), origin.getY(), origin.getZ());
        int block = LightTexture.block(base);
        int sky = LightTexture.sky(base);
        Vec3 center = box.getCenter();
        for (BlockPos sample : new BlockPos[] {BlockPos.containing(center), BlockPos.containing(center.x, box.maxY + 0.5, center.z)}) {
            int light = LevelRenderer.getLightColor(level, sample);
            block = Math.max(block, LightTexture.block(light));
            sky = Math.max(sky, LightTexture.sky(light));
        }
        return LightTexture.pack(block, sky);
    }

    public static void renderAll(ClientLevel level, PoseStack poses, Vec3 camera, float tickDelta, MultiBufferSource consumers, boolean flush) {
        List<StatueBlockEntity> snapshot = new ArrayList<>(StatueTracker.all());
        for (StatueBlockEntity entity : snapshot) {
            if (entity.isRemoved() || entity.getLevel() != level || !inRange(entity, camera)) {
                continue;
            }
            BlockPos pos = entity.getBlockPos();
            poses.pushPose();
            poses.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
            draw(entity, tickDelta, poses, consumers, LevelRenderer.getLightColor(level, pos));
            poses.popPose();
        }
        if (flush) {
            Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
        }
    }

    public static void report(Vec3 camera) {
        ChiselConfig config = ChiselConfig.current();
        if (!config.debugRendering) {
            return;
        }
        long now = Util.getMillis();
        if (now - lastReport < 5000L) {
            return;
        }
        lastReport = now;
        CobblemonChisel.LOGGER.info("Statue debug: mode={} tracked={} limit={}", config.renderMode, StatueTracker.size(), limit());
        for (StatueBlockEntity entity : new ArrayList<>(StatueTracker.all())) {
            CobblemonChisel.LOGGER.info(
                "Statue debug: {} at {} distance={} inRange={} removed={}",
                entity.data().species(),
                entity.getBlockPos().toShortString(),
                (int) Math.sqrt(entity.getBlockPos().distToLowCornerSqr(camera.x, camera.y, camera.z)),
                inRange(entity, camera),
                entity.isRemoved()
            );
        }
    }
}
