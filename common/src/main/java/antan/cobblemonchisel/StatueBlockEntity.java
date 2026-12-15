package antan.cobblemonchisel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class StatueBlockEntity extends BlockEntity {
    private StatueData data = StatueData.DEFAULT;
    private UUID owner;
    private float facing;
    private List<BlockPos> parts = List.of();
    private Object clientCache;

    public StatueBlockEntity(BlockPos pos, BlockState state) {
        super(Content.STATUE_ENTITY.get(), pos, state);
    }

    public StatueData data() {
        return data;
    }

    public UUID owner() {
        return owner;
    }

    public void owner(UUID value) {
        owner = value;
    }

    public float facing() {
        return facing;
    }

    public void facing(float value) {
        facing = value;
    }

    public List<BlockPos> parts() {
        return parts;
    }

    public Object clientCache() {
        return clientCache;
    }

    public void clientCache(Object value) {
        clientCache = value;
    }

    public StatueData itemData() {
        return data.turned(-facing);
    }

    public void update(StatueData value) {
        data = value;
        parts = ChiselConfig.current().collision ? Footprint.occupied(value) : List.of();
        clientCache = null;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level.isClientSide()) {
            StatueTracker.add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        StatueTracker.remove(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        StatueData.CODEC.encodeStart(NbtOps.INSTANCE, data).result().ifPresent(encoded -> tag.put("statue", encoded));
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        tag.putFloat("facing", facing);
        tag.putLongArray("parts", parts.stream().mapToLong(BlockPos::asLong).toArray());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        Tag element = tag.get("statue");
        if (element != null) {
            StatueData.CODEC.parse(NbtOps.INSTANCE, element).result().ifPresent(value -> data = value);
        }
        facing = tag.getFloat("facing");
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        parts = Arrays.stream(tag.getLongArray("parts")).mapToObj(BlockPos::of).toList();
        clientCache = null;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }
}
