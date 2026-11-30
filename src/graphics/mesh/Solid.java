package graphics.mesh;

import graphics.buffer.IndexBuffer;
import graphics.buffer.VertexBuffer;
import transforms.Mat4;
import transforms.Mat4Identity;
import transforms.Point3D;

public abstract class Solid {

    private final IndexBuffer indexBuffer;
    private final VertexBuffer vertexBuffer;
    private final Point3D center;
    private Mat4 model;

    protected Solid(VertexBuffer vertexBuffer, IndexBuffer indexBuffer) {
        if (vertexBuffer == null || indexBuffer == null) {
            throw new IllegalArgumentException("Solid buffers must not be null");
        }
        if (indexBuffer.size() % 3 != 0) {
            throw new IllegalArgumentException("Triangle index count must be divisible by three");
        }

        for (int i = 0; i < indexBuffer.size(); i++) {
            int vertexIndex = indexBuffer.get(i);
            if (vertexIndex < 0 || vertexIndex >= vertexBuffer.size()) {
                throw new IllegalArgumentException("Vertex index out of range: " + vertexIndex);
            }
        }

        this.vertexBuffer = vertexBuffer;
        this.indexBuffer = indexBuffer;
        this.center = computeCenter(vertexBuffer);
        this.model = new Mat4Identity();
    }

    private static Point3D computeCenter(VertexBuffer vertexBuffer) {
        if (vertexBuffer.size() == 0) {
            return new Point3D(0, 0, 0);
        }
        double minX = Double.POSITIVE_INFINITY, maxX = Double.NEGATIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < vertexBuffer.size(); i++) {
            Point3D p = vertexBuffer.get(i);
            minX = Math.min(minX, p.getX());
            maxX = Math.max(maxX, p.getX());
            minY = Math.min(minY, p.getY());
            maxY = Math.max(maxY, p.getY());
            minZ = Math.min(minZ, p.getZ());
            maxZ = Math.max(maxZ, p.getZ());
        }
        return new Point3D((minX + maxX) / 2.0, (minY + maxY) / 2.0, (minZ + maxZ) / 2.0);
    }

    public IndexBuffer getIndexBuffer() {
        return indexBuffer;
    }

    public VertexBuffer getVertexBuffer() {
        return vertexBuffer;
    }

    public Point3D getCenter() {
        return center;
    }

    public Mat4 getModel() {
        return model;
    }

    public void setModel(Mat4 model) {
        if (model == null) {
            throw new IllegalArgumentException("Model matrix must not be null");
        }
        this.model = model;
    }

    public void resetModel() {
        this.model = new Mat4Identity();
    }

}
