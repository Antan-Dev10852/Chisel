package antan.cobblemonchisel;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

import java.util.function.Supplier;

public final class Content {
    public static final Supplier<DataComponentType<StatueData>> STATUE_DATA = Platform.get().register(
        BuiltInRegistries.DATA_COMPONENT_TYPE,
        CobblemonChisel.id("statue"),
        () -> DataComponentType.<StatueData>builder()
            .persistent(StatueData.CODEC)
            .networkSynchronized(ByteBufCodecs.fromCodec(StatueData.CODEC))
            .build()
    );

    public static final Supplier<StatueBlock> STATUE_BLOCK = Platform.get().register(
        BuiltInRegistries.BLOCK,
        CobblemonChisel.id("statue"),
        () -> new StatueBlock(settings())
    );

    public static final Supplier<StatuePartBlock> PART_BLOCK = Platform.get().register(
        BuiltInRegistries.BLOCK,
        CobblemonChisel.id("statue_part"),
        () -> new StatuePartBlock(settings())
    );

    public static final Supplier<BlockEntityType<StatueBlockEntity>> STATUE_ENTITY = Platform.get().register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE,
        CobblemonChisel.id("statue"),
        () -> Platform.get().blockEntityType(StatueBlockEntity::new, STATUE_BLOCK.get())
    );

    public static final Supplier<BlockEntityType<StatuePartBlockEntity>> PART_ENTITY = Platform.get().register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE,
        CobblemonChisel.id("statue_part"),
        () -> Platform.get().blockEntityType(StatuePartBlockEntity::new, PART_BLOCK.get())
    );

    public static final Supplier<Item> CHISEL = Platform.get().register(
        BuiltInRegistries.ITEM,
        CobblemonChisel.id("pokemon_chisel"),
        () -> new ChiselItem(new Item.Properties().stacksTo(1))
    );

    public static final Supplier<StatueItem> STATUE_ITEM = Platform.get().register(
        BuiltInRegistries.ITEM,
        CobblemonChisel.id("statue"),
        () -> new StatueItem(STATUE_BLOCK.get(), new Item.Properties())
    );

    public static final Supplier<CreativeModeTab> TAB = Platform.get().register(
        BuiltInRegistries.CREATIVE_MODE_TAB,
        CobblemonChisel.id("main"),
        () -> Platform.get().creativeTabBuilder()
            .title(Component.translatable("itemGroup.cobblemonchisel"))
            .icon(() -> new ItemStack(CHISEL.get()))
            .displayItems((parameters, output) -> output.accept(CHISEL.get()))
            .build()
    );

    private Content() {
    }

    private static BlockBehaviour.Properties settings() {
        return BlockBehaviour.Properties.of()
            .strength(-1f, 3600000f)
            .noOcclusion()
            .noLootTable()
            .dynamicShape()
            .pushReaction(PushReaction.BLOCK)
            .isRedstoneConductor((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos) -> false);
    }

    public static ItemStack stackOf(StatueData data) {
        ItemStack stack = new ItemStack(STATUE_ITEM.get());
        stack.set(STATUE_DATA.get(), data);
        return stack;
    }

    public static void init() {
    }
}
