package graphics.mesh;

import graphics.buffer.IndexBuffer;
import graphics.buffer.VertexBuffer;
import transforms.Mat4;
import transforms.Mat4Identity;
import transforms.Point3D;

import java.awt.Color;
import java.util.List;

public final class Axis extends Solid {

    private static final double DEFAULT_LENGTH = 1.0;
    private static final double ARROW_LENGTH_RATIO = 0.08;
    private static final double ARROW_RADIUS_RATIO = 0.03;
    private static final Mat4 IDENTITY = new Mat4Identity();

    private final Color color;

    private Axis(VertexBuffer vertexBuffer, IndexBuffer indexBuffer, Color color) {
        super(vertexBuffer, indexBuffer);
        this.color = color;
    }

    public static Axis x() {
        return x(DEFAULT_LENGTH);
    }

    public static Axis x(double length) {
        double arrowBase = length * (1.0 - ARROW_LENGTH_RATIO);
        double r = length * ARROW_RADIUS_RATIO;
        return new Axis(
            new VertexBuffer(
                new Point3D(0.0, 0.0, 0.0),
                new Point3D(length, 0.0, 0.0),
                new Point3D(arrowBase,  r, 0.0),
                new Point3D(arrowBase, -r, 0.0),
                new Point3D(arrowBase, 0.0,  r),
                new Point3D(arrowBase, 0.0, -r)
            ),
            createIndices(),
            Color.RED
        );
    }

    public static Axis y() {
        return y(DEFAULT_LENGTH);
    }

    public static Axis y(double length) {
        double arrowBase = length * (1.0 - ARROW_LENGTH_RATIO);
        double r = length * ARROW_RADIUS_RATIO;
        return new Axis(
            new VertexBuffer(
                new Point3D(0.0, 0.0, 0.0),
                new Point3D(0.0, length, 0.0),
                new Point3D( r, arrowBase, 0.0),
                new Point3D(-r, arrowBase, 0.0),
                new Point3D(0.0, arrowBase,  r),
                new Point3D(0.0, arrowBase, -r)
            ),
            createIndices(),
            Color.GREEN
        );
    }

    public static Axis z() {
        return z(DEFAULT_LENGTH);
    }

    public static Axis z(double length) {
        double arrowBase = length * (1.0 - ARROW_LENGTH_RATIO);
        double r = length * ARROW_RADIUS_RATIO;
        return new Axis(
            new VertexBuffer(
                new Point3D(0.0, 0.0, 0.0),
                new Point3D(0.0, 0.0, length),
                new Point3D( r, 0.0, arrowBase),
                new Point3D(-r, 0.0, arrowBase),
                new Point3D(0.0,  r, arrowBase),
                new Point3D(0.0, -r, arrowBase)
            ),
            createIndices(),
            Color.BLUE
        );
    }

    public static List<Axis> createAxes() {
        return createAxes(DEFAULT_LENGTH);
    }

    public static List<Axis> createAxes(double length) {
        return List.of(x(length), y(length), z(length));
    }

    private static IndexBuffer createIndices() {
        return new IndexBuffer(
            0, 1,
            1, 2,
            1, 3,
            1, 4,
            1, 5
        );
    }

    public Color getColor() {
        return color;
    }

    @Override
    public Mat4 getModel() {
        return IDENTITY;
    }

    @Override
    public void setModel(Mat4 model) {
        throw new UnsupportedOperationException("Coordinate axes cannot be transformed");
    }

    @Override
    public void resetModel() {
        // Coordinate axes always use the identity matrix and cannot be transformed.
    }

}
