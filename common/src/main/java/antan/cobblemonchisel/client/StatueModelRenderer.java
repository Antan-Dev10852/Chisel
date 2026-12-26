package antan.cobblemonchisel.client;

import antan.cobblemonchisel.CobblemonChisel;
import antan.cobblemonchisel.Footprint;
import antan.cobblemonchisel.StatueData;
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState;
import com.cobblemon.mod.common.client.render.models.blockbench.PosableModel;
import com.cobblemon.mod.common.client.render.models.blockbench.pose.Pose;
import com.cobblemon.mod.common.client.render.models.blockbench.repository.RenderContext;
import com.cobblemon.mod.common.client.render.models.blockbench.repository.VaryingModelRepository;
import com.cobblemon.mod.common.entity.PoseType;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Species;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import kotlin.Unit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class StatueModelRenderer {
    private static final Set<String> FAILED = new HashSet<>();
    private static final Map<StatueData, FloatingState> ITEM_STATES = new HashMap<>();

    private interface Action {
        void run() throws Exception;
    }

    private StatueModelRenderer() {
    }

    private static PosableModel poser(ResourceLocation id, StatueData data, FloatingState state) {
        state.setCurrentAspects(new HashSet<>(data.aspects()));
        return VaryingModelRepository.INSTANCE.getPoser(id, state);
    }

    public static List<String> poses(StatueData data) {
        ResourceLocation id = data.speciesId();
        if (id == null) {
            return List.of();
        }
        try {
            List<String> names = new ArrayList<>(poser(id, data, new FloatingState()).getPoses().keySet());
            names.sort(String::compareTo);
            return names;
        } catch (Exception e) {
            return List.of();
        }
    }

    private static String poseName(PosableModel model, FloatingState state, String requested) {
        Map<String, Pose> poses = model.getPoses();
        if (poses.containsKey(requested)) {
            return requested;
        }
        for (Map.Entry<String, Pose> entry : poses.entrySet()) {
            if (entry.getValue().getPoseTypes().contains(PoseType.STAND) && entry.getValue().isSuitable(state)) {
                return entry.getKey();
            }
        }
        for (Map.Entry<String, Pose> entry : poses.entrySet()) {
            if (entry.getValue().getPoseTypes().contains(PoseType.PROFILE)) {
                return entry.getKey();
            }
        }
        return poses.keySet().stream().findFirst().orElse(null);
    }

    private static void report(StatueData data, String stage, Exception error) {
        if (FAILED.add(data.species() + " " + data.aspects() + " " + stage)) {
            CobblemonChisel.LOGGER.error("Could not render statue of {} {} at stage {}", data.species(), data.aspects(), stage, error);
        }
    }

    private static void attempt(StatueData data, String stage, Runnable recover, Action action) {
        try {
            action.run();
        } catch (Exception e) {
            report(data, stage, e);
            recover.run();
        }
    }

    public static void render(StatueData data, FloatingState state, float ticks, PoseStack poses, MultiBufferSource consumers, int light, float yaw, float scale, int tint) {
        ResourceLocation id = data.speciesId();
        Species species = data.resolveSpecies();
        if (id == null || species == null) {
            return;
        }
        poses.pushPose();
        try {
            PosableModel model = poser(id, data, state);
            boolean plain = data.material().isEmpty();
            ResourceLocation texture = MaterialTextures.of(VaryingModelRepository.INSTANCE.getTexture(id, state), data.material());
            Set<String> aspects = state.getCurrentAspects();
            FormData form = species.getForm(aspects);
            float baseScale = form.getBaseScale();
            RenderContext context = new RenderContext();
            context.put(RenderContext.Companion.getTEXTURE(), texture);
            context.put(RenderContext.Companion.getSCALE(), baseScale);
            context.put(RenderContext.Companion.getSPECIES(), id);
            context.put(RenderContext.Companion.getASPECTS(), aspects);
            context.put(RenderContext.Companion.getRENDER_STATE(), RenderContext.RenderState.WORLD);
            context.put(RenderContext.Companion.getPOSABLE_STATE(), state);
            context.put(RenderContext.Companion.getDO_QUIRKS(), false);
            model.setContext(context);
            state.setCurrentModel(model);
            state.setCurrentPose(null);
            attempt(data, "pose", () -> { }, () -> {
                state.updatePartialTicks(ticks - state.getAnimationSeconds() * 20f);
                state.setCurrentPose(poseName(model, state, data.pose()));
            });

            poses.mulPose(Axis.YP.rotationDegrees(180f - yaw));
            float total = scale * baseScale;
            poses.scale(total, total, total);
            poses.scale(-1f, -1f, 1f);

            attempt(data, "animation", model::setDefault, () -> model.applyAnimations(null, state, 0f, 0f, 0f, 0f, 0f));
            RenderType layer = tint == -1 && !data.material().equals("crystal") ? RenderType.entityCutout(texture) : RenderType.entityTranslucentCull(texture);
            VertexConsumer buffer = consumers.getBuffer(layer);
            boolean[] drawn = {false};
            if (plain) attempt(data, "layers", () -> { }, () -> model.withLayerContext(consumers, state, VaryingModelRepository.INSTANCE.getLayers(id, state), () -> {
                model.render(context, poses, buffer, light, OverlayTexture.NO_OVERLAY, tint);
                drawn[0] = true;
                return Unit.INSTANCE;
            }));
            if (!drawn[0]) {
                model.render(context, poses, consumers.getBuffer(layer), light, OverlayTexture.NO_OVERLAY, tint);
            }
            model.setDefault();
        } catch (Exception e) {
            report(data, "model", e);
        } finally {
            poses.popPose();
        }
    }

    public static void renderStatue(StatueData data, FloatingState state, float ticks, PoseStack poses, MultiBufferSource consumers, int light, int tint) {
        float lift = Footprint.pedestalHeight(data);
        poses.pushPose();
        ResourceLocation blockId = ResourceLocation.tryParse(data.pedestal());
        if (lift > 0f && blockId != null && tint == -1) {
            float width = Footprint.width(data);
            poses.pushPose();
            poses.mulPose(Axis.YP.rotationDegrees(-data.yaw()));
            poses.translate(-width / 2.0, 0.0, -width / 2.0);
            poses.scale(width, lift, width);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                BuiltInRegistries.BLOCK.get(blockId).defaultBlockState(), poses, consumers, light, OverlayTexture.NO_OVERLAY
            );
            poses.popPose();
        }
        poses.translate(0.0, lift, 0.0);
        double middle = (Footprint.box(data).getYsize() - lift) / 2.0;
        poses.pushPose();
        poses.translate(0.0, middle, 0.0);
        poses.mulPose(Axis.YP.rotationDegrees(-data.yaw()));
        poses.mulPose(Axis.XP.rotationDegrees(data.pitch()));
        poses.mulPose(Axis.ZP.rotationDegrees(data.roll()));
        poses.mulPose(Axis.YP.rotationDegrees(data.yaw()));
        poses.translate(0.0, -middle, 0.0);
        render(data, state, ticks, poses, consumers, light, data.yaw(), data.scale(), tint);
        poses.popPose();
        poses.popPose();
        if (!data.plaque().isEmpty() && tint == -1) {
            plaque(data, lift, poses, consumers, light);
        }
    }

    private static void plaque(StatueData data, float lift, PoseStack poses, MultiBufferSource consumers, int light) {
        Font font = Minecraft.getInstance().font;
        float width = Footprint.width(data);
        int length = Math.max(font.width(data.plaque()), 1);
        float size = Math.min(0.02f, Math.min(width * 0.9f / length, lift > 0f ? lift * 0.7f / 9f : 0.02f));
        poses.pushPose();
        poses.mulPose(Axis.YP.rotationDegrees(-data.yaw()));
        poses.translate(0.0, lift > 0f ? lift / 2.0 : 0.2, width / 2.0 + 0.01);
        poses.scale(size, -size, size);
        font.drawInBatch(data.plaque(), -length / 2f, -4f, 0xFFFFFFFF, false, poses.last().pose(), consumers, Font.DisplayMode.NORMAL, 0xB0000000, light);
        poses.popPose();
    }

    public static void renderStatue(StatueData data, FloatingState state, float ticks, PoseStack poses, MultiBufferSource consumers, int light) {
        renderStatue(data, state, ticks, poses, consumers, light, -1);
    }

    private static float height(StatueData data) {
        Species species = data.resolveSpecies();
        if (species == null) {
            return 1f;
        }
        FormData form = species.getForm(new HashSet<>(data.aspects()));
        return Math.max(Math.max(form.getHitbox().height(), form.getHitbox().width()), 0.4f) * form.getBaseScale();
    }

    public static void draw(GuiGraphics graphics, StatueData data, FloatingState state, float ticks, float centerX, float bottomY, float size, float yaw, float pitch) {
        StatueData shown = data.withScale(1f).withYaw(yaw + 180f);
        float pixels = size / (height(data) + Footprint.pedestalHeight(data));
        PoseStack poses = graphics.pose();
        BufferSource consumers = Minecraft.getInstance().renderBuffers().bufferSource();
        graphics.flush();
        poses.pushPose();
        poses.translate((double) centerX, (double) bottomY, 150.0);
        poses.scale(pixels, pixels, -pixels);
        poses.mulPose(Axis.ZP.rotationDegrees(180f));
        poses.mulPose(Axis.XP.rotationDegrees(pitch));
        Lighting.setupForFlatItems();
        renderStatue(shown, state, ticks, poses, consumers, LightTexture.FULL_BRIGHT);
        consumers.endBatch();
        Lighting.setupFor3DItems();
        poses.popPose();
    }

    public static void renderItem(StatueData data, PoseStack poses, MultiBufferSource consumers, int light) {
        if (ITEM_STATES.size() > 256) {
            ITEM_STATES.clear();
        }
        FloatingState state = ITEM_STATES.computeIfAbsent(data, key -> new FloatingState());
        float fit = 0.9f / (height(data) + Footprint.pedestalHeight(data));
        poses.pushPose();
        poses.translate(0.5, 0.05, 0.5);
        renderStatue(data.withScale(fit).withYaw(25f), state, data.frame(), poses, consumers, light);
        poses.popPose();
    }
}
