package antan.cobblemonchisel.neoforge;

import antan.cobblemonchisel.BlockEntityFactory;
import antan.cobblemonchisel.CobblemonChisel;
import antan.cobblemonchisel.PlatformHooks;
import net.minecraft.core.Registry;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class NeoForgePlatform implements PlatformHooks {
    private final IEventBus modBus;
    private final Map<ResourceLocation, DeferredRegister<?>> registers = new HashMap<>();

    public NeoForgePlatform(IEventBus modBus) {
        this.modBus = modBus;
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T, R extends T> Supplier<R> register(Registry<T> registry, ResourceLocation id, Supplier<R> factory) {
        DeferredRegister<T> register = (DeferredRegister<T>) registers.computeIfAbsent(registry.key().location(), key -> {
            DeferredRegister<T> created = DeferredRegister.create(registry, CobblemonChisel.MOD_ID);
            created.register(modBus);
            return created;
        });
        return register.register(id.getPath(), factory);
    }

    @Override
    public <T extends BlockEntity> BlockEntityType<T> blockEntityType(BlockEntityFactory<T> factory, Block... blocks) {
        return BlockEntityType.Builder.of(factory::create, blocks).build(null);
    }

    @Override
    public CreativeModeTab.Builder creativeTabBuilder() {
        return CreativeModeTab.builder();
    }

    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }
}
