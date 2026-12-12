package pw.cmdev.fox.displayextensions;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

final class CollisionBoxTransform {
    private static final float AXIS_EPSILON = 1.0e-5f;
    private static final double MIN_EXTENT = 1.0e-7;
    private static final int SLICES_PER_BLOCK = 8;
    private static final int MAX_SLICES_PER_AXIS = 16;
    private static final int[][] FACES = {
            {0, 2, 6, 4}, {1, 3, 7, 5},
            {0, 1, 5, 4}, {2, 3, 7, 6},
            {0, 1, 3, 2}, {4, 5, 7, 6}
    };

    private CollisionBoxTransform() {}

    static List<AABB> transform(AABB local, Matrix4f matrix, Vec3 position) {
        List<Vector3f> corners = transformCorners(local, matrix);
        if (isAxisAligned(matrix)) {
            AABB box = boundsOrNull(List.of(corners), position);
            return box == null ? List.of() : List.of(box);
        }

        List<List<Vector3f>> faces = createFaces(corners, matrix.determinant() < 0);
        double minX = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (Vector3f corner : corners) {
            minX = Math.min(minX, corner.x);
            maxX = Math.max(maxX, corner.x);
            minZ = Math.min(minZ, corner.z);
            maxZ = Math.max(maxZ, corner.z);
        }

        int xSlices = sliceCount(maxX - minX);
        int zSlices = sliceCount(maxZ - minZ);
        List<AABB> boxes = new ArrayList<>(xSlices * zSlices);
        for (int x = 0; x < xSlices; x++) {
            double x0 = minX + (maxX - minX) * x / xSlices;
            double x1 = minX + (maxX - minX) * (x + 1) / xSlices;
            List<List<Vector3f>> xClipped = clipFaces(faces, 0, x0, true);
            xClipped = clipFaces(xClipped, 0, x1, false);
            for (int z = 0; z < zSlices; z++) {
                double z0 = minZ + (maxZ - minZ) * z / zSlices;
                double z1 = minZ + (maxZ - minZ) * (z + 1) / zSlices;
                List<List<Vector3f>> clipped = clipFaces(xClipped, 2, z0, true);
                clipped = clipFaces(clipped, 2, z1, false);

                AABB box = boundsOrNull(clipped, position);
                if (box != null) boxes.add(box);
            }
        }
        return boxes;
    }

    private static int sliceCount(double extent) {
        return Math.max(1, Math.min(MAX_SLICES_PER_AXIS, (int) Math.ceil(extent * SLICES_PER_BLOCK)));
    }

    private static List<Vector3f> transformCorners(AABB box, Matrix4f matrix) {
        List<Vector3f> corners = new ArrayList<>(8);
        for (int corner = 0; corner < 8; corner++) {
            Vector3f point = new Vector3f(
                    (float) ((corner & 1) == 0 ? box.minX : box.maxX),
                    (float) ((corner & 2) == 0 ? box.minY : box.maxY),
                    (float) ((corner & 4) == 0 ? box.minZ : box.maxZ)
            );
            matrix.transformPosition(point);
            corners.add(point);
        }
        return corners;
    }

    private static List<List<Vector3f>> createFaces(List<Vector3f> corners, boolean mirrored) {
        List<List<Vector3f>> faces = new ArrayList<>(FACES.length);
        for (int[] indices : FACES) {
            List<Vector3f> face = new ArrayList<>(indices.length);
            for (int i = 0; i < indices.length; i++) {
                int index = indices[mirrored ? indices.length - i - 1 : i];
                face.add(corners.get(index));
            }
            faces.add(face);
        }
        return faces;
    }

    private static List<List<Vector3f>> clipFaces(
            List<List<Vector3f>> faces,
            int axis,
            double bound,
            boolean keepGreater
    ) {
        List<List<Vector3f>> result = new ArrayList<>(faces.size());
        for (List<Vector3f> face : faces) {
            List<Vector3f> clipped = clip(face, axis, bound, keepGreater);
            if (!clipped.isEmpty()) result.add(clipped);
        }
        return result;
    }

    private static List<Vector3f> clip(List<Vector3f> polygon, int axis, double bound, boolean keepGreater) {
        if (polygon.isEmpty()) return List.of();
        List<Vector3f> result = new ArrayList<>(polygon.size() + 2);
        for (int i = 0; i < polygon.size(); i++) {
            Vector3f a = polygon.get(i);
            Vector3f b = polygon.get((i + 1) % polygon.size());
            double aValue = coordinate(a, axis);
            double bValue = coordinate(b, axis);
            double aDistance = keepGreater ? aValue - bound : bound - aValue;
            double bDistance = keepGreater ? bValue - bound : bound - bValue;

            if (aDistance >= 0) result.add(a);
            if ((aDistance >= 0) != (bDistance >= 0)) {
                double t = aDistance / (aDistance - bDistance);
                result.add(new Vector3f(
                        (float) (a.x + (b.x - a.x) * t),
                        (float) (a.y + (b.y - a.y) * t),
                        (float) (a.z + (b.z - a.z) * t)
                ));
            }
        }
        return result;
    }

    private static double coordinate(Vector3f point, int axis) {
        return axis == 0 ? point.x : point.z;
    }

    private static AABB boundsOrNull(List<List<Vector3f>> faces, Vec3 position) {
        if (faces.isEmpty()) return null;
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (List<Vector3f> face : faces) {
            for (Vector3f point : face) {
                minX = Math.min(minX, point.x);
                minY = Math.min(minY, point.y);
                minZ = Math.min(minZ, point.z);
                maxX = Math.max(maxX, point.x);
                maxY = Math.max(maxY, point.y);
                maxZ = Math.max(maxZ, point.z);
            }
        }
        if (maxX - minX < MIN_EXTENT || maxY - minY < MIN_EXTENT || maxZ - minZ < MIN_EXTENT) return null;
        return new AABB(
                position.x + minX, position.y + minY, position.z + minZ,
                position.x + maxX, position.y + maxY, position.z + maxZ
        );
    }

    private static boolean isAxisAligned(Matrix4f matrix) {
        boolean[] usedColumns = new boolean[3];
        for (int row = 0; row < 3; row++) {
            int nonZeroCount = 0;
            for (int column = 0; column < 3; column++) {
                if (Math.abs(matrix.get(column, row)) > AXIS_EPSILON) {
                    if (usedColumns[column]) return false;
                    usedColumns[column] = true;
                    nonZeroCount++;
                }
            }
            if (nonZeroCount != 1) return false;
        }
        return true;
    }
}
