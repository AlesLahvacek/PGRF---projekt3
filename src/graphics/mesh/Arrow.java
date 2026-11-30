package graphics.mesh;

import graphics.buffer.IndexBuffer;
import graphics.buffer.VertexBuffer;
import transforms.Point3D;

public final class Arrow extends Solid {

    public Arrow() {
        // WireframeMeshRenderer čte indexy po dvojicích (i += 2), zatímco Solid vyžaduje počet indexů dělitelný 3.
        // Proto jsou horní a dolní hrana těla šipky rozděleny středovým bodem na dvě kolineární úsečky (9 hran = 18 indexů).
        super(
            new VertexBuffer(
                new Point3D(-0.60,  0.20, 0.0), // 0: levý horní roh těla
                new Point3D(-0.175, 0.20, 0.0), // 1: střed horní hrany těla
                new Point3D( 0.25,  0.20, 0.0), // 2: vnitřní horní roh
                new Point3D( 0.25,  0.50, 0.0), // 3: horní cíp šipky
                new Point3D( 0.65,  0.00, 0.0), // 4: špička šipky
                new Point3D( 0.25, -0.50, 0.0), // 5: dolní cíp šipky
                new Point3D( 0.25, -0.20, 0.0), // 6: vnitřní dolní roh
                new Point3D(-0.175,-0.20, 0.0), // 7: střed dolní hrany těla
                new Point3D(-0.60, -0.20, 0.0)  // 8: levý dolní roh těla
            ),
            new IndexBuffer(
                0, 1,
                1, 2,
                2, 3,
                3, 4,
                4, 5,
                5, 6,
                6, 7,
                7, 8,
                8, 0
            )
        );
    }

}
