package antan.cobblemonchisel;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class ChiselCommands {
    private static final int PAGE = 8;

    private ChiselCommands() {
    }

    private static boolean admin(CommandSourceStack source) {
        return source.hasPermission(Math.max(2, ChiselConfig.current().operatorLevel));
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("chisel")
            .then(Commands.literal("undo")
                .executes(context -> StatueActions.undo(context.getSource().getPlayerOrException()) ? 1 : 0))
            .then(Commands.literal("list").requires(ChiselCommands::admin)
                .executes(context -> list(context.getSource(), 1))
                .then(Commands.argument("page", IntegerArgumentType.integer(1))
                    .executes(context -> list(context.getSource(), IntegerArgumentType.getInteger(context, "page")))))
            .then(Commands.literal("find").requires(ChiselCommands::admin)
                .executes(context -> find(context.getSource())))
            .then(Commands.literal("remove").requires(ChiselCommands::admin)
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                    .executes(context -> remove(context.getSource(), BlockPosArgument.getLoadedBlockPos(context, "pos")))))
            .then(Commands.literal("transfer").requires(ChiselCommands::admin)
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                    .then(Commands.argument("player", EntityArgument.player())
                        .executes(context -> transfer(context.getSource(), BlockPosArgument.getLoadedBlockPos(context, "pos"), EntityArgument.getPlayer(context, "player"))))))
            .then(Commands.literal("reload").requires(ChiselCommands::admin)
                .executes(context -> reload(context.getSource()))));
    }

    private static void reply(CommandSourceStack source, String key, Object... args) {
        source.sendSuccess(() -> Component.translatable("command.cobblemonchisel." + key, args), false);
    }

    private static void line(CommandSourceStack source, Map.Entry<BlockPos, StatueRegistry.Record> entry) {
        var owner = entry.getValue().owner();
        String name = owner == null ? "-" : source.getServer().getProfileCache() == null ? owner.toString()
            : source.getServer().getProfileCache().get(owner).map(profile -> profile.getName()).orElse(owner.toString());
        reply(source, "entry", entry.getValue().species(), entry.getKey().toShortString(), name);
    }

    private static int list(CommandSourceStack source, int page) {
        List<Map.Entry<BlockPos, StatueRegistry.Record>> entries = new ArrayList<>(StatueRegistry.of(source.getLevel()).statues().entrySet());
        int pages = Math.max(1, (entries.size() + PAGE - 1) / PAGE);
        int shown = Math.min(page, pages);
        reply(source, "header", entries.size(), shown, pages);
        entries.stream().skip((long) (shown - 1) * PAGE).limit(PAGE).forEach(entry -> line(source, entry));
        return entries.size();
    }

    private static int find(CommandSourceStack source) {
        BlockPos origin = BlockPos.containing(source.getPosition());
        List<Map.Entry<BlockPos, StatueRegistry.Record>> entries = new ArrayList<>(StatueRegistry.of(source.getLevel()).statues().entrySet());
        entries.sort(Comparator.comparingDouble(entry -> entry.getKey().distSqr(origin)));
        entries.stream().limit(5).forEach(entry -> line(source, entry));
        if (entries.isEmpty()) {
            reply(source, "none");
        }
        return entries.size();
    }

    private static int remove(CommandSourceStack source, BlockPos pos) throws CommandSyntaxException {
        if (!(source.getLevel().getBlockEntity(pos) instanceof StatueBlockEntity)) {
            StatueRegistry.of(source.getLevel()).remove(pos);
            reply(source, "none");
            return 0;
        }
        source.getLevel().removeBlock(pos, false);
        reply(source, "removed", pos.toShortString());
        return 1;
    }

    private static int transfer(CommandSourceStack source, BlockPos pos, ServerPlayer player) {
        if (!(source.getLevel().getBlockEntity(pos) instanceof StatueBlockEntity statue)) {
            reply(source, "none");
            return 0;
        }
        statue.owner(player.getUUID());
        statue.setChanged();
        StatueRegistry.of(source.getLevel()).put(pos, statue.data().species(), player.getUUID());
        reply(source, "transferred", player.getDisplayName());
        return 1;
    }

    private static int reload(CommandSourceStack source) {
        ChiselConfig.load();
        ServerNetworking.broadcastConfig(source.getServer());
        reply(source, "reloaded");
        return 1;
    }
}
