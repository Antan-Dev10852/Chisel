package antan.cobblemonchisel.network;

import antan.cobblemonchisel.CobblemonChisel;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RotatePayload(boolean reverse) implements CustomPacketPayload {
    public static final Type<RotatePayload> TYPE = new Type<>(CobblemonChisel.id("rotate"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RotatePayload> CODEC = StreamCodec.ofMember(RotatePayload::write, RotatePayload::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(reverse);
    }

    private static RotatePayload read(RegistryFriendlyByteBuf buf) {
        return new RotatePayload(buf.readBoolean());
    }

    @Override
    public Type<RotatePayload> type() {
        return TYPE;
    }
}
