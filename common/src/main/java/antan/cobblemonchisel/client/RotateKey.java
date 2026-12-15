package antan.cobblemonchisel.client;

import antan.cobblemonchisel.Platform;
import antan.cobblemonchisel.network.RotatePayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class RotateKey {
    public static final KeyMapping KEY = new KeyMapping("key.cobblemonchisel.rotate", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.cobblemonchisel");

    private RotateKey() {
    }

    public static void tick(Minecraft client) {
        while (KEY.consumeClick()) {
            RotatePayload payload = ClientHooks.rotateRequest(client);
            if (payload != null) {
                Platform.get().sendToServer(payload);
            }
        }
    }
}
