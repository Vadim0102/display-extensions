package pw.cmdev.fox.displayextensions;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class DisplayCollisions {
    private static final Map<Level, SpatialIndex> WORLD_INDEXES =
            Collections.synchronizedMap(new WeakHashMap<>());

    private DisplayCollisions() {}

    public static boolean isEnabledFor(Display display) {
        DisplayCollisionConfig config = DisplayCollisionConfig.get();
        if (display instanceof Display.BlockDisplay) return config.blockDisplayCollisions;
        if (display instanceof Display.ItemDisplay) return config.itemDisplayCollisions;
        return false;
    }

    public static boolean hasCollision(Display display) {
        return isEnabledFor(display) && !CollisionTags.disablesCollision(display);
    }

    public static boolean collisionsEnabledFor(Entity entity) {
        DisplayCollisionConfig config = DisplayCollisionConfig.get();
        return entity instanceof Player ? config.playerCollisions : config.otherEntityCollisions;
    }

    public static void track(Entity entity, Level level) {
        if (entity instanceof Display display) index(level).track(display);
    }

    public static void untrack(Entity entity, Level level) {
        if (entity instanceof Display display) index(level).untrack(display);
    }

    public static List<Display> loadedDisplays(Level world) {
        return index(world).loadedDisplays();
    }

    public static void tick(Level world) {
        index(world).refresh();
    }

    public static List<VoxelShape> getCollisions(Level world, Entity source, AABB query) {
        if (source != null && !collisionsEnabledFor(source)) return List.of();

        SpatialIndex spatialIndex = index(world);
        List<VoxelShape> collisions = new ArrayList<>();
        for (Display display : spatialIndex.query(query)) {
            if (display == source || display.isRemoved() || !hasCollision(display)) continue;
            for (AABB box : spatialIndex.boxes(display)) {
                if (box.intersects(query)) collisions.add(Shapes.create(box));
            }
        }
        return collisions;
    }

    private static SpatialIndex index(Level level) {
        synchronized (WORLD_INDEXES) {
            return WORLD_INDEXES.computeIfAbsent(level, ignored -> new SpatialIndex());
        }
    }

    private static CacheKey key(Display display) {
        DisplayTransformAccess access = (DisplayTransformAccess) display;
        Vector3fc translation = access.displayExtensions$getTranslation();
        Vector3fc scale = access.displayExtensions$getScale();
        Quaternionfc left = access.displayExtensions$getLeftRotation();
        Quaternionfc right = access.displayExtensions$getRightRotation();
        BlockState blockState = display instanceof Display.BlockDisplay block
                ? ((BlockDisplayAccess) block).displayExtensions$getBlockState()
                : null;

        return new CacheKey(
                display.getX(), display.getY(), display.getZ(),
                display.getYRot(), display.getXRot(),
                translation.x(), translation.y(), translation.z(),
                scale.x(), scale.y(), scale.z(),
                left.x(), left.y(), left.z(), left.w(),
                right.x(), right.y(), right.z(), right.w(),
                blockState
        );
    }

    private static List<AABB> buildBoxes(Display display, CacheKey key) {
        VoxelShape shape = localShape(display, key.blockState);
        if (shape.isEmpty()) return List.of();

        Matrix4f transform = transform(key);
        Vec3 position = new Vec3(key.x, key.y, key.z);
        List<AABB> boxes = new ArrayList<>();
        for (AABB localBox : shape.toAabbs()) {
            boxes.addAll(CollisionBoxTransform.transform(localBox, transform, position));
        }
        return List.copyOf(boxes);
    }

    private static VoxelShape localShape(Display display, BlockState blockState) {
        if (display instanceof Display.BlockDisplay) {
            if (blockState == null || blockState.isAir()) return Shapes.empty();
            return blockState.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty());
        }
        if (display instanceof Display.ItemDisplay) {
            return Shapes.box(-0.5, -0.5, -1.0 / 32.0, 0.5, 0.5, 1.0 / 32.0);
        }
        return Shapes.empty();
    }

    private static Matrix4f transform(CacheKey key) {
        Vector3fc translation = new org.joml.Vector3f(key.tx, key.ty, key.tz);
        Vector3fc scale = new org.joml.Vector3f(key.sx, key.sy, key.sz);
        Quaternionfc left = new Quaternionf(key.lx, key.ly, key.lz, key.lw);
        Quaternionfc right = new Quaternionf(key.rx, key.ry, key.rz, key.rw);

        return new Matrix4f()
                .rotateYXZ((float) Math.toRadians(-key.yaw), (float) Math.toRadians(key.pitch), 0)
                .translate(translation)
                .rotate(new Quaternionf(left))
                .scale(scale)
                .rotate(new Quaternionf(right));
    }

    private record CacheKey(
            double x, double y, double z, float yaw, float pitch,
            float tx, float ty, float tz, float sx, float sy, float sz,
            float lx, float ly, float lz, float lw,
            float rx, float ry, float rz, float rw,
            BlockState blockState
    ) {}

    private record Cell(int x, int y, int z) {}

    private record CachedShape(CacheKey key, List<AABB> boxes, AABB bounds, List<Cell> cells) {}

    private static final class SpatialIndex {
        private static final double CELL_SIZE = 4.0;
        private static final long MAX_CELLS_PER_DISPLAY = 256;
        private static final long MAX_QUERY_CELLS = 4096;

        private final Set<Display> displays = new HashSet<>();
        private final Map<Display, CachedShape> shapes = new HashMap<>();
        private final Map<Cell, Set<Display>> cells = new HashMap<>();
        private final Set<Display> oversized = new HashSet<>();

        synchronized void track(Display display) {
            displays.add(display);
            refresh(display);
        }

        synchronized void untrack(Display display) {
            displays.remove(display);
            remove(display);
        }

        synchronized List<Display> loadedDisplays() {
            return List.copyOf(displays);
        }

        synchronized void refresh() {
            for (Display display : displays) {
                if (display.isRemoved()) {
                    remove(display);
                } else {
                    refresh(display);
                }
            }
            displays.removeIf(Entity::isRemoved);
        }

        synchronized List<Display> query(AABB query) {
            int minX = cellCoordinate(query.minX);
            int minY = cellCoordinate(query.minY);
            int minZ = cellCoordinate(query.minZ);
            int maxX = cellCoordinate(query.maxX);
            int maxY = cellCoordinate(query.maxY);
            int maxZ = cellCoordinate(query.maxZ);
            long cellCount = cellCount(minX, minY, minZ, maxX, maxY, maxZ, MAX_QUERY_CELLS);
            if (cellCount > MAX_QUERY_CELLS) return List.copyOf(displays);

            Set<Display> candidates = new HashSet<>(oversized);
            for (long x = minX; x <= maxX; x++) {
                for (long y = minY; y <= maxY; y++) {
                    for (long z = minZ; z <= maxZ; z++) {
                        Set<Display> inCell = cells.get(new Cell((int) x, (int) y, (int) z));
                        if (inCell != null) candidates.addAll(inCell);
                    }
                }
            }
            return List.copyOf(candidates);
        }

        synchronized List<AABB> boxes(Display display) {
            CachedShape shape = shapes.get(display);
            return shape == null ? List.of() : shape.boxes;
        }

        private void refresh(Display display) {
            CacheKey currentKey = key(display);
            CachedShape previous = shapes.get(display);
            if (previous != null && previous.key.equals(currentKey)) return;

            List<AABB> boxes = buildBoxes(display, currentKey);
            AABB bounds = bounds(boxes);
            remove(display);
            if (bounds == null) {
                shapes.put(display, new CachedShape(currentKey, boxes, null, List.of()));
                return;
            }

            List<Cell> coveredCells = coveredCells(bounds);
            if (coveredCells == null) {
                shapes.put(display, new CachedShape(currentKey, boxes, bounds, List.of()));
                oversized.add(display);
                return;
            }
            CachedShape current = new CachedShape(currentKey, boxes, bounds, coveredCells);
            shapes.put(display, current);
            for (Cell cell : coveredCells) {
                cells.computeIfAbsent(cell, ignored -> new HashSet<>()).add(display);
            }
        }

        private void remove(Display display) {
            CachedShape previous = shapes.remove(display);
            oversized.remove(display);
            if (previous == null) return;
            for (Cell cell : previous.cells) {
                Set<Display> inCell = cells.get(cell);
                if (inCell != null) {
                    inCell.remove(display);
                    if (inCell.isEmpty()) cells.remove(cell);
                }
            }
        }

        private static AABB bounds(List<AABB> boxes) {
            if (boxes.isEmpty()) return null;
            AABB result = boxes.getFirst();
            for (int i = 1; i < boxes.size(); i++) result = result.minmax(boxes.get(i));
            return result;
        }

        private static List<Cell> coveredCells(AABB bounds) {
            int minX = cellCoordinate(bounds.minX);
            int minY = cellCoordinate(bounds.minY);
            int minZ = cellCoordinate(bounds.minZ);
            int maxX = cellCoordinate(bounds.maxX);
            int maxY = cellCoordinate(bounds.maxY);
            int maxZ = cellCoordinate(bounds.maxZ);
            long count = cellCount(minX, minY, minZ, maxX, maxY, maxZ, MAX_CELLS_PER_DISPLAY);
            if (count > MAX_CELLS_PER_DISPLAY) return null;

            List<Cell> covered = new ArrayList<>((int) count);
            for (long x = minX; x <= maxX; x++) {
                for (long y = minY; y <= maxY; y++) {
                    for (long z = minZ; z <= maxZ; z++) covered.add(new Cell((int) x, (int) y, (int) z));
                }
            }
            return covered;
        }

        private static long cellCount(
                int minX, int minY, int minZ,
                int maxX, int maxY, int maxZ,
                long limit
        ) {
            long x = (long) maxX - minX + 1;
            long y = (long) maxY - minY + 1;
            long z = (long) maxZ - minZ + 1;
            if (x > limit || y > limit || z > limit || x * y > limit) return limit + 1;
            long xy = x * y;
            if (xy * z > limit) return limit + 1;
            return xy * z;
        }

        private static int cellCoordinate(double coordinate) {
            return (int) Math.floor(coordinate / CELL_SIZE);
        }
    }

    public interface DisplayTransformAccess {
        Vector3fc displayExtensions$getTranslation();
        Vector3fc displayExtensions$getScale();
        Quaternionfc displayExtensions$getLeftRotation();
        Quaternionfc displayExtensions$getRightRotation();
    }

    public interface BlockDisplayAccess {
        BlockState displayExtensions$getBlockState();
    }
}
