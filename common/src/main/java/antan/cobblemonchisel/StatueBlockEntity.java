package antan.cobblemonchisel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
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
    private boolean solid;
    private boolean powered;
    private long activeUntil;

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

    public long activeUntil() {
        return activeUntil;
    }

    public void trigger() {
        if (level == null || data.action().isEmpty() || level.getGameTime() < activeUntil) {
            return;
        }
        activeUntil = level.getGameTime() + 60L;
        ResourceLocation species = data.speciesId();
        if (species != null && (data.action().equals("cry") || data.action().equals("both"))) {
            SoundEvent cry = SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("cobblemon", "pokemon." + species.getPath() + ".cry"));
            level.playSound(null, worldPosition, cry, SoundSource.BLOCKS, 1f, 1f);
        }
        sync();
    }

    public void power(boolean value) {
        if (powered == value) {
            return;
        }
        powered = value;
        setChanged();
        if (value) {
            trigger();
        }
    }

    public void refreshParts() {
        if (level == null || level.isClientSide()) {
            return;
        }
        Footprint.clear(level, worldPosition, parts);
        solid = ChiselConfig.current().collision;
        parts = Footprint.fill(level, worldPosition, data);
        sync();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StatueBlockEntity statue) {
        if (level.getGameTime() % 40L == Math.floorMod(pos.asLong(), 40L) && statue.solid != ChiselConfig.current().collision) {
            statue.refreshParts();
        }
    }

    private void sync() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public StatueData itemData() {
        return data.turned(-facing);
    }

    public void update(StatueData value) {
        data = value;
        clientCache = null;
        register();
        sync();
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level.isClientSide()) {
            StatueTracker.add(this);
        } else {
            register();
        }
    }

    private void register() {
        if (level instanceof ServerLevel server) {
            StatueRegistry.of(server).put(worldPosition, data.species(), owner);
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
        tag.putBoolean("solid", solid);
        tag.putBoolean("powered", powered);
        tag.putLong("active", activeUntil);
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
        solid = tag.contains("solid") ? tag.getBoolean("solid") : !parts.isEmpty();
        powered = tag.getBoolean("powered");
        activeUntil = tag.getLong("active");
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
