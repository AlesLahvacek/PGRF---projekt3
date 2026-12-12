package graphics.mesh;

import graphics.buffer.IndexBuffer;
import graphics.buffer.VertexBuffer;
import transforms.Point3D;

public final class Cone extends Solid {

    private static final int SEGMENTS = 12;
    private static final double CENTER_X = 0.0;
    private static final double CENTER_Y = -0.72;
    private static final double BASE_Z = -0.25;
    private static final double RADIUS = 0.24;
    private static final double APEX_Z = 0.32;

    public Cone() {
        super(createVertexBuffer(), createIndexBuffer());
    }

    private static VertexBuffer createVertexBuffer() {
        Point3D[] vertices = new Point3D[SEGMENTS + 1];
        for (int i = 0; i < SEGMENTS; i++) {
            double angle = 2.0 * Math.PI * i / SEGMENTS;
            double x = CENTER_X + RADIUS * Math.cos(angle);
            double y = CENTER_Y + RADIUS * Math.sin(angle);
            vertices[i] = new Point3D(x, y, BASE_Z);
        }
        vertices[SEGMENTS] = new Point3D(CENTER_X, CENTER_Y, APEX_Z);
        return new VertexBuffer(vertices);
    }

    private static IndexBuffer createIndexBuffer() {
        int[] indices = new int[SEGMENTS * 4];
        int apexIndex = SEGMENTS;
        int offset = 0;
        for (int i = 0; i < SEGMENTS; i++) {
            int next = (i + 1) % SEGMENTS;
            indices[offset++] = i;
            indices[offset++] = next;
            indices[offset++] = i;
            indices[offset++] = apexIndex;
        }
        return new IndexBuffer(indices);
    }

}
