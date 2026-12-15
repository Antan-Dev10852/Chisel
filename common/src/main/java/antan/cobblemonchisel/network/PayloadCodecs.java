package antan.cobblemonchisel.network;

import antan.cobblemonchisel.StatueData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

final class PayloadCodecs {
    private PayloadCodecs() {
    }

    static void writeData(FriendlyByteBuf buf, StatueData data) {
        Tag tag = StatueData.CODEC.encodeStart(NbtOps.INSTANCE, data).result().orElseThrow();
        buf.writeNbt(tag);
    }

    static StatueData readData(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        if (tag == null) {
            return StatueData.DEFAULT;
        }
        return StatueData.CODEC.parse(NbtOps.INSTANCE, tag).result().orElse(StatueData.DEFAULT);
    }

    static void writeStrings(FriendlyByteBuf buf, List<String> values) {
        buf.writeVarInt(values.size());
        values.forEach(buf::writeUtf);
    }

    static List<String> readStrings(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<String> values = new ArrayList<>(size);
        for (int index = 0; index < size; index++) {
            values.add(buf.readUtf());
        }
        return values;
    }
}
