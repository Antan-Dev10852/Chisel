package antan.cobblemonchisel.network;

import antan.cobblemonchisel.CobblemonChisel;
import antan.cobblemonchisel.StatueData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ConfirmPayload(BlockPos pos, StatueData data) implements CustomPacketPayload {
    public static final Type<ConfirmPayload> TYPE = new Type<>(CobblemonChisel.id("confirm"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConfirmPayload> CODEC = StreamCodec.ofMember(ConfirmPayload::write, ConfirmPayload::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(pos != null);
        if (pos != null) {
            buf.writeBlockPos(pos);
        }
        PayloadCodecs.writeData(buf, data);
    }

    private static ConfirmPayload read(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBoolean() ? buf.readBlockPos() : null;
        return new ConfirmPayload(pos, PayloadCodecs.readData(buf));
    }

    @Override
    public Type<ConfirmPayload> type() {
        return TYPE;
    }
}
