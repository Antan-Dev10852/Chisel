package antan.cobblemonchisel;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Species;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

public final class Footprint {
    private static final double EPSILON = 1.0E-4;

    private Footprint() {
    }

    private static FormData form(StatueData data) {
        Species species = data.resolveSpecies();
        return species == null ? null : species.getForm(new HashSet<>(data.aspects()));
    }

    public static float width(StatueData data) {
        FormData form = form(data);
        if (form == null) {
            return 1f;
        }
        return Math.max(form.getHitbox().width() * form.getBaseScale() * data.scale(), 0.125f);
    }

    public static float pedestalHeight(StatueData data) {
        if (data.pedestal().isEmpty()) {
            return 0f;
        }
        return Mth.clamp(ChiselConfig.current().pedestalHeight, 0.0625f, 2f);
    }

    public static AABB box(StatueData data) {
        double width = 1.0;
        double height = 1.0;
        FormData form = form(data);
        if (form != null) {
            width = form.getHitbox().width() * form.getBaseScale() * data.scale();
            height = form.getHitbox().height() * form.getBaseScale() * data.scale();
        }
        width = Math.max(width, 0.125);
        height = Math.max(height, 0.125) + pedestalHeight(data);
        double x = 0.5 + data.offsetX();
        double y = data.offsetY();
        double z = 0.5 + data.offsetZ();
        return new AABB(x - width / 2, y, z - width / 2, x + width / 2, y + height, z + width / 2);
    }

    public static VoxelShape shape(StatueData data, BlockPos relative) {
        AABB box = box(data).move(-relative.getX(), -relative.getY(), -relative.getZ());
        double minX = Math.max(box.minX, 0.0);
        double minY = Math.max(box.minY, 0.0);
        double minZ = Math.max(box.minZ, 0.0);
        double maxX = Math.min(box.maxX, 1.0);
        double maxY = Math.min(box.maxY, 1.0);
        double maxZ = Math.min(box.maxZ, 1.0);
        if (maxX - minX <= EPSILON || maxY - minY <= EPSILON || maxZ - minZ <= EPSILON) {
            return Shapes.empty();
        }
        return Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public static List<BlockPos> occupied(StatueData data) {
        AABB box = box(data);
        List<BlockPos> result = new ArrayList<>();
        int minX = Mth.floor(box.minX + EPSILON);
        int maxX = Mth.floor(box.maxX - EPSILON);
        int minY = Mth.floor(Math.max(box.minY, 0.0) + EPSILON);
        int maxY = Mth.floor(box.maxY - EPSILON);
        int minZ = Mth.floor(box.minZ + EPSILON);
        int maxZ = Mth.floor(box.maxZ - EPSILON);
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (x != 0 || y != 0 || z != 0) {
                        result.add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        return result;
    }

    private static AABB area(StatueData data, BlockPos core) {
        return box(data).move(core.getX(), core.getY(), core.getZ());
    }

    private static List<LivingEntity> overlapping(Level level, BlockPos core, StatueData data) {
        if (!ChiselConfig.current().collision) {
            return List.of();
        }
        List<LivingEntity> result = new ArrayList<>();
        for (Entity entity : level.getEntities((Entity) null, area(data, core), candidate -> candidate instanceof LivingEntity && !candidate.isSpectator())) {
            if (entity instanceof LivingEntity living) {
                result.add(living);
            }
        }
        return result;
    }

    public static boolean obstructed(Level level, BlockPos core, StatueData data) {
        List<LivingEntity> entities = overlapping(level, core, data);
        if (!ChiselConfig.current().moveEntitiesOutOfWay) {
            return !entities.isEmpty();
        }
        return entities.stream().anyMatch(entity -> escape(level, core, data, entity).isEmpty());
    }

    private static Optional<Vec3> escape(Level level, BlockPos core, StatueData data, LivingEntity entity) {
        AABB area = area(data, core);
        AABB body = entity.getBoundingBox();
        double half = body.getXsize() / 2 + 0.05;
        List<Vec3> options = new ArrayList<>();
        for (double extra : new double[] {0.0, 1.0, 2.0, 4.0}) {
            double west = area.minX - half - extra;
            double east = area.maxX + half + extra;
            double north = area.minZ - half - extra;
            double south = area.maxZ + half + extra;
            for (double lift : new double[] {0.0, 1.0, 2.0, -1.0}) {
                double y = entity.getY() + lift;
                options.add(new Vec3(west, y, entity.getZ()));
                options.add(new Vec3(east, y, entity.getZ()));
                options.add(new Vec3(entity.getX(), y, north));
                options.add(new Vec3(entity.getX(), y, south));
                options.add(new Vec3(west, y, north));
                options.add(new Vec3(west, y, south));
                options.add(new Vec3(east, y, north));
                options.add(new Vec3(east, y, south));
            }
        }
        options.add(new Vec3(entity.getX(), area.maxY + 0.05, entity.getZ()));
        Vec3 origin = entity.position();
        options.sort(Comparator.comparingDouble(option -> option.distanceToSqr(origin)));
        return options.stream()
            .filter(option -> level.getWorldBorder().isWithinBounds(BlockPos.containing(option)) && level.noCollision(entity, body.move(option.subtract(origin))))
            .findFirst();
    }

    public static void moveAside(Level level, BlockPos core, StatueData data) {
        if (!ChiselConfig.current().moveEntitiesOutOfWay) {
            return;
        }
        for (LivingEntity entity : overlapping(level, core, data)) {
            escape(level, core, data, entity).ifPresent(target -> {
                entity.stopRiding();
                entity.teleportTo(target.x, target.y, target.z);
            });
        }
    }

    public static boolean fits(Level level, BlockPos core, StatueData data) {
        if (!ChiselConfig.current().collision) {
            return true;
        }
        for (BlockPos offset : occupied(data)) {
            BlockPos pos = core.offset(offset);
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) {
                return false;
            }
            boolean ours = level.getBlockEntity(pos) instanceof StatuePartBlockEntity part && part.core().equals(core);
            if (!ours && !level.getBlockState(pos).canBeReplaced()) {
                return false;
            }
        }
        return true;
    }

    public static boolean protectedFrom(Player player, Level level, BlockPos core, StatueData data) {
        return ChiselConfig.current().collision && occupied(data).stream().anyMatch(offset -> !level.mayInteract(player, core.offset(offset)));
    }

    public static List<BlockPos> fill(Level level, BlockPos core, StatueData data) {
        List<BlockPos> placed = new ArrayList<>();
        if (!ChiselConfig.current().collision) {
            return placed;
        }
        for (BlockPos offset : occupied(data)) {
            BlockPos pos = core.offset(offset);
            if (level.isOutsideBuildHeight(pos) || !level.getBlockState(pos).canBeReplaced()) {
                continue;
            }
            boolean water = level.getFluidState(pos).getType() == Fluids.WATER;
            level.setBlock(pos, Content.PART_BLOCK.get().defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, water), 2);
            if (level.getBlockEntity(pos) instanceof StatuePartBlockEntity part) {
                part.link(core);
                placed.add(offset);
            }
        }
        return placed;
    }

    public static void clear(Level level, BlockPos core, List<BlockPos> parts) {
        for (BlockPos offset : parts) {
            BlockPos pos = core.offset(offset);
            if (level.getBlockEntity(pos) instanceof StatuePartBlockEntity part && part.core().equals(core)) {
                level.removeBlock(pos, false);
            }
        }
    }
}
