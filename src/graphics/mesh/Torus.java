package graphics.mesh;

import graphics.buffer.IndexBuffer;
import graphics.buffer.VertexBuffer;
import transforms.Point3D;

public final class Torus extends Solid {

    // Alespoň jeden z počtů segmentů musí být dělitelný 3, aby počet indexů (4 * MAJOR * MINOR) splnil kontrolu v Solid.
    private static final int MAJOR_SEGMENTS = 18;
    private static final int MINOR_SEGMENTS = 12;

    private static final double MAJOR_RADIUS = 0.19;
    private static final double MINOR_RADIUS = 0.075;

    private static final double CENTER_X = -0.36;
    private static final double CENTER_Y = 0.70;
    private static final double CENTER_Z = 0.25;

    // Náklon kolem osy X (a mírně Y), aby byl při rovnoběžném průmětu vidět 3D tvar prstence i otvor uprostřed.
    private static final double TILT_X = Math.toRadians(52);
    private static final double TILT_Y = Math.toRadians(12);

    public Torus() {
        super(createVertexBuffer(), createIndexBuffer());
    }

    private static VertexBuffer createVertexBuffer() {
        Point3D[] vertices = new Point3D[MAJOR_SEGMENTS * MINOR_SEGMENTS];
        double cosX = Math.cos(TILT_X);
        double sinX = Math.sin(TILT_X);
        double cosY = Math.cos(TILT_Y);
        double sinY = Math.sin(TILT_Y);

        for (int i = 0; i < MAJOR_SEGMENTS; i++) {
            double u = 2.0 * Math.PI * i / MAJOR_SEGMENTS;
            double cosU = Math.cos(u);
            double sinU = Math.sin(u);

            for (int j = 0; j < MINOR_SEGMENTS; j++) {
                double v = 2.0 * Math.PI * j / MINOR_SEGMENTS;
                double ringRadius = MAJOR_RADIUS + MINOR_RADIUS * Math.cos(v);

                double x = ringRadius * cosU;
                double y = ringRadius * sinU;
                double z = MINOR_RADIUS * Math.sin(v);

                // Otočení kolem osy X
                double yRotX = y * cosX - z * sinX;
                double zRotX = y * sinX + z * cosX;

                // Mírné otočení kolem osy Y
                double xRot = x * cosY + zRotX * sinY;
                double zRot = -x * sinY + zRotX * cosY;

                vertices[i * MINOR_SEGMENTS + j] = new Point3D(
                        CENTER_X + xRot,
                        CENTER_Y + yRotX,
                        CENTER_Z + zRot
                );
            }
        }
        return new VertexBuffer(vertices);
    }

    private static IndexBuffer createIndexBuffer() {
        int[] indices = new int[MAJOR_SEGMENTS * MINOR_SEGMENTS * 4];
        int offset = 0;

        for (int i = 0; i < MAJOR_SEGMENTS; i++) {
            int nextI = (i + 1) % MAJOR_SEGMENTS;
            for (int j = 0; j < MINOR_SEGMENTS; j++) {
                int nextJ = (j + 1) % MINOR_SEGMENTS;

                int current = i * MINOR_SEGMENTS + j;
                int alongRing = nextI * MINOR_SEGMENTS + j;
                int aroundTube = i * MINOR_SEGMENTS + nextJ;

                // Hrana podél hlavního prstence
                indices[offset++] = current;
                indices[offset++] = alongRing;

                // Hrana okolo průřezu trubky
                indices[offset++] = current;
                indices[offset++] = aroundTube;
            }
        }
        return new IndexBuffer(indices);
    }

}
