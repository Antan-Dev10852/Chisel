package antan.cobblemonchisel.network;

import antan.cobblemonchisel.CobblemonChisel;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ConfigUpdatePayload(String json) implements CustomPacketPayload {
    public static final Type<ConfigUpdatePayload> TYPE = new Type<>(CobblemonChisel.id("config_update"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigUpdatePayload> CODEC = StreamCodec.ofMember(ConfigUpdatePayload::write, ConfigUpdatePayload::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(json, 65536);
    }

    private static ConfigUpdatePayload read(RegistryFriendlyByteBuf buf) {
        return new ConfigUpdatePayload(buf.readUtf(65536));
    }

    @Override
    public Type<ConfigUpdatePayload> type() {
        return TYPE;
    }
}
