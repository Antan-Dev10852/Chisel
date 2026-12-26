package antan.cobblemonchisel.network;

import antan.cobblemonchisel.CobblemonChisel;
import antan.cobblemonchisel.StatueData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record OpenPayload(BlockPos pos, StatueData data, Limits limits, List<PartyEntry> party) implements CustomPacketPayload {
    public static final Type<OpenPayload> TYPE = new Type<>(CobblemonChisel.id("open"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenPayload> CODEC = StreamCodec.ofMember(OpenPayload::write, OpenPayload::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(pos != null);
        if (pos != null) {
            buf.writeBlockPos(pos);
        }
        PayloadCodecs.writeData(buf, data);
        buf.writeFloat(limits.minScale());
        buf.writeFloat(limits.maxScale());
        buf.writeFloat(limits.horizontal());
        buf.writeFloat(limits.minVertical());
        buf.writeFloat(limits.maxVertical());
        buf.writeVarInt(limits.maxFrame());
        PayloadCodecs.writeStrings(buf, limits.blacklist());
        PayloadCodecs.writeStrings(buf, limits.pedestals());
        buf.writeVarInt(party.size());
        party.forEach(entry -> {
            buf.writeUtf(entry.species());
            PayloadCodecs.writeStrings(buf, entry.aspects());
        });
    }

    private static OpenPayload read(RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBoolean() ? buf.readBlockPos() : null;
        StatueData data = PayloadCodecs.readData(buf);
        float minScale = buf.readFloat();
        float maxScale = buf.readFloat();
        float horizontal = buf.readFloat();
        float minVertical = buf.readFloat();
        float maxVertical = buf.readFloat();
        int maxFrame = buf.readVarInt();
        Limits limits = new Limits(minScale, maxScale, horizontal, minVertical, maxVertical, maxFrame, PayloadCodecs.readStrings(buf), PayloadCodecs.readStrings(buf));
        int size = buf.readVarInt();
        List<PartyEntry> party = new ArrayList<>();
        for (int index = 0; index < size; index++) {
            party.add(new PartyEntry(buf.readUtf(), PayloadCodecs.readStrings(buf)));
        }
        return new OpenPayload(pos, data, limits, party);
    }

    @Override
    public Type<OpenPayload> type() {
        return TYPE;
    }
}
