package graphics.mesh;

import graphics.buffer.IndexBuffer;
import graphics.buffer.VertexBuffer;
import transforms.Point3D;

public final class Cone extends Solid {

    // constants for calcs
    private static final int SEGMENTS = 12;
    private static final double CENTER_X = 0.62;
    private static final double BASE_Y = -0.32;
    private static final double CENTER_Z = 0.25;
    private static final double RADIUS_X = 0.25;
    private static final double RADIUS_Y = 0.09;
    private static final double RADIUS_Z = 0.15;
    private static final double APEX_Y = 0.45;

    public Cone() {
        super(createVertexBuffer(), createIndexBuffer());
    }


    private static VertexBuffer createVertexBuffer() {
        Point3D[] vertices = new Point3D[SEGMENTS + 1];
        for (int i = 0; i < SEGMENTS; i++) {
            double angle = 2.0 * Math.PI * i / SEGMENTS;
            double x = CENTER_X + RADIUS_X * Math.cos(angle);
            double y = BASE_Y + RADIUS_Y * Math.sin(angle);
            double z = CENTER_Z + RADIUS_Z * Math.sin(angle);
            vertices[i] = new Point3D(x, y, z);
        }
        vertices[SEGMENTS] = new Point3D(CENTER_X, APEX_Y, CENTER_Z);
        return new VertexBuffer(vertices);
    }

    private static IndexBuffer createIndexBuffer() {
        int[] indices = new int[SEGMENTS * 4];
        int apexIndex = SEGMENTS;
        int offset = 0;
        for (int i = 0; i < SEGMENTS; i++) {
            int next = (i + 1) % SEGMENTS;
            // base
            indices[offset++] = i;
            indices[offset++] = next;
            // pointy end
            indices[offset++] = i;
            indices[offset++] = apexIndex;
        }
        return new IndexBuffer(indices);
    }

}
