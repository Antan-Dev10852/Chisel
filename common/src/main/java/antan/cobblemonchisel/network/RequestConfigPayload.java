package antan.cobblemonchisel.network;

import antan.cobblemonchisel.CobblemonChisel;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class RequestConfigPayload implements CustomPacketPayload {
    public static final Type<RequestConfigPayload> TYPE = new Type<>(CobblemonChisel.id("config_request"));
    public static final RequestConfigPayload INSTANCE = new RequestConfigPayload();
    public static final StreamCodec<RegistryFriendlyByteBuf, RequestConfigPayload> CODEC = StreamCodec.unit(INSTANCE);

    private RequestConfigPayload() {
    }

    @Override
    public Type<RequestConfigPayload> type() {
        return TYPE;
    }
}
