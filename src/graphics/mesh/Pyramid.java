package graphics.mesh;

import graphics.buffer.IndexBuffer;
import graphics.buffer.VertexBuffer;
import transforms.Point3D;

public final class Pyramid extends Solid {

    public Pyramid() {
        super(
            new VertexBuffer(
                new Point3D(-0.88,  -0.42, 0.0),
                new Point3D(-0.46,  -0.42, 0.0),
                new Point3D(-0.37,  -0.18, 0.4),
                new Point3D(-0.79,  -0.18, 0.4),
                new Point3D(-0.625,  0.45, 0.2),
                new Point3D(-0.67,  -0.42, 0.0)
            ),
            new IndexBuffer(
                0, 5,
                5, 1,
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
