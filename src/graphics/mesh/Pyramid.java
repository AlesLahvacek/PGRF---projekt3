package graphics.mesh;

import graphics.buffer.IndexBuffer;
import graphics.buffer.VertexBuffer;
import transforms.Point3D;

public final class Pyramid extends Solid {

    private static final double CENTER_X = 0.0;
    private static final double CENTER_Y = 0.72;
    private static final double HALF_BASE = 0.22;
    private static final double BASE_Z = -0.25;
    private static final double APEX_Z = 0.32;

    public Pyramid() {
        super(
            new VertexBuffer(
                new Point3D(CENTER_X - HALF_BASE, CENTER_Y - HALF_BASE, BASE_Z),
                new Point3D(CENTER_X + HALF_BASE, CENTER_Y - HALF_BASE, BASE_Z),
                new Point3D(CENTER_X + HALF_BASE, CENTER_Y + HALF_BASE, BASE_Z),
                new Point3D(CENTER_X - HALF_BASE, CENTER_Y + HALF_BASE, BASE_Z),
                new Point3D(CENTER_X, CENTER_Y, APEX_Z)
            ),
            new IndexBuffer(
                0, 1,
                1, 2,
                2, 3,
                3, 0,
                0, 4,
                1, 4,
                2, 4,
                3, 4
            )
        );
    }

}
