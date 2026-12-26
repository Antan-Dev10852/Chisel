package antan.cobblemonchisel.network;

import antan.cobblemonchisel.CobblemonChisel;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ConfigDataPayload(String json, boolean editable, boolean open) implements CustomPacketPayload {
    public static final Type<ConfigDataPayload> TYPE = new Type<>(CobblemonChisel.id("config_data"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigDataPayload> CODEC = StreamCodec.ofMember(ConfigDataPayload::write, ConfigDataPayload::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(json, 65536);
        buf.writeBoolean(editable);
        buf.writeBoolean(open);
    }

    private static ConfigDataPayload read(RegistryFriendlyByteBuf buf) {
        return new ConfigDataPayload(buf.readUtf(65536), buf.readBoolean(), buf.readBoolean());
    }

    @Override
    public Type<ConfigDataPayload> type() {
        return TYPE;
    }
}
