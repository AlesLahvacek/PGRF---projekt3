package graphics.mesh;

import graphics.buffer.IndexBuffer;
import graphics.buffer.VertexBuffer;
import transforms.Point3D;

public final class Torus extends Solid {

    private static final int MAJOR_SEGMENTS = 18;
    private static final int MINOR_SEGMENTS = 12;

    private static final double MAJOR_RADIUS = 0.19;
    private static final double MINOR_RADIUS = 0.075;

    private static final double CENTER_X = 0.0;
    private static final double CENTER_Y = 0.36;
    private static final double CENTER_Z = 0.62;

    // Mírný náklon vůči rovině YZ, aby byl zepředu dobře patrný 3D tvar prstence i otvor uprostřed.
    private static final double TILT_Y = Math.toRadians(28);
    private static final double TILT_Z = Math.toRadians(15);

    public Torus() {
        super(createVertexBuffer(), createIndexBuffer());
    }

    private static VertexBuffer createVertexBuffer() {
        Point3D[] vertices = new Point3D[MAJOR_SEGMENTS * MINOR_SEGMENTS];
        double cosY = Math.cos(TILT_Y);
        double sinY = Math.sin(TILT_Y);
        double cosZ = Math.cos(TILT_Z);
        double sinZ = Math.sin(TILT_Z);

        for (int i = 0; i < MAJOR_SEGMENTS; i++) {
            double u = 2.0 * Math.PI * i / MAJOR_SEGMENTS;
            double cosU = Math.cos(u);
            double sinU = Math.sin(u);

            for (int j = 0; j < MINOR_SEGMENTS; j++) {
                double v = 2.0 * Math.PI * j / MINOR_SEGMENTS;
                double ringRadius = MAJOR_RADIUS + MINOR_RADIUS * Math.cos(v);

                // Základní prstenec v rovině YZ (čelem ke kameře dívající se podél +X)
                double x = MINOR_RADIUS * Math.sin(v);
                double y = ringRadius * cosU;
                double z = ringRadius * sinU;

                // Náklon kolem osy Y
                double xRotY = x * cosY + z * sinY;
                double zRotY = -x * sinY + z * cosY;

                // Mírné pootočení kolem osy Z
                double xRot = xRotY * cosZ - y * sinZ;
                double yRot = xRotY * sinZ + y * cosZ;

                vertices[i * MINOR_SEGMENTS + j] = new Point3D(
                        CENTER_X + xRot,
                        CENTER_Y + yRot,
                        CENTER_Z + zRotY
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

                indices[offset++] = current;
                indices[offset++] = alongRing;

                indices[offset++] = current;
                indices[offset++] = aroundTube;
            }
        }
        return new IndexBuffer(indices);
    }

}
