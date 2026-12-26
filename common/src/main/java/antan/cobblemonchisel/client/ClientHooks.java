package antan.cobblemonchisel.client;

import antan.cobblemonchisel.ChiselConfig;
import antan.cobblemonchisel.Content;
import antan.cobblemonchisel.StatueData;
import antan.cobblemonchisel.network.ConfigDataPayload;
import antan.cobblemonchisel.network.OpenPayload;
import antan.cobblemonchisel.network.RotatePayload;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;

public final class ClientHooks {
    private ClientHooks() {
    }

    public static void init() {
        ClientPrefs.load();
    }

    public static void onOpen(OpenPayload payload) {
        Minecraft.getInstance().setScreen(new ChiselScreen(payload.pos(), payload.data(), payload.limits(), payload.party()));
    }

    public static void onConfigData(ConfigDataPayload payload) {
        Minecraft client = Minecraft.getInstance();
        ChiselConfig server = ChiselConfig.parse(payload.json());
        if (server != null && !client.hasSingleplayerServer()) {
            ChiselConfig.sync(server);
        }
        if (payload.open()) {
            client.setScreen(new ConfigScreen(payload.json(), payload.editable()));
        }
    }

    public static void renderStatueItem(ItemStack stack, PoseStack poses, MultiBufferSource consumers, int light) {
        StatueData data = stack.get(Content.STATUE_DATA.get());
        if (data != null && ChiselConfig.current().itemModels) {
            StatueModelRenderer.renderItem(data, poses, consumers, light);
        }
    }

    public static RotatePayload rotateRequest(Minecraft client) {
        LocalPlayer player = client.player;
        if (player != null && player.getMainHandItem().is(Content.STATUE_ITEM.get())) {
            return new RotatePayload(player.isShiftKeyDown());
        }
        return null;
    }
}
