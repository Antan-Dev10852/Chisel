package antan.cobblemonchisel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class StatueRegistry extends SavedData {
    public record Record(String species, UUID owner) {
    }

    private final Map<BlockPos, Record> statues = new LinkedHashMap<>();

    public static StatueRegistry of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(StatueRegistry::new, StatueRegistry::load, null), "cobblemonchisel_statues");
    }

    private static StatueRegistry load(CompoundTag tag, HolderLookup.Provider registries) {
        StatueRegistry registry = new StatueRegistry();
        ListTag list = tag.getList("statues", Tag.TAG_COMPOUND);
        for (int index = 0; index < list.size(); index++) {
            CompoundTag entry = list.getCompound(index);
            registry.statues.put(BlockPos.of(entry.getLong("pos")), new Record(entry.getString("species"), entry.hasUUID("owner") ? entry.getUUID("owner") : null));
        }
        return registry;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        statues.forEach((pos, record) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("pos", pos.asLong());
            entry.putString("species", record.species());
            if (record.owner() != null) {
                entry.putUUID("owner", record.owner());
            }
            list.add(entry);
        });
        tag.put("statues", list);
        return tag;
    }

    public Map<BlockPos, Record> statues() {
        return statues;
    }

    public void put(BlockPos pos, String species, UUID owner) {
        Record record = new Record(species, owner);
        if (!record.equals(statues.put(pos.immutable(), record))) {
            setDirty();
        }
    }

    public void remove(BlockPos pos) {
        if (statues.remove(pos) != null) {
            setDirty();
        }
    }
}
