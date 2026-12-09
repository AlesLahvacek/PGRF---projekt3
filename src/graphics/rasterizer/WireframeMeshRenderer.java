package graphics.rasterizer;

import graphics.buffer.IndexBuffer;
import graphics.buffer.VertexBuffer;
import graphics.mesh.Solid;
import graphics.viewport.Viewport;
import transforms.Camera;
import transforms.Mat4;
import transforms.Point2D;
import transforms.Point3D;

import java.awt.Color;

public final class WireframeMeshRenderer implements MeshRenderer {

    private static final double EPSILON = 1e-9;

    private final LineRasterizer lineRasterizer;

    public WireframeMeshRenderer(LineRasterizer lineRasterizer) {
        this.lineRasterizer = lineRasterizer;
    }

    @Override
    public void render(Solid solid, Viewport viewport, int color) {
        IndexBuffer indexBuffer = solid.getIndexBuffer();
        VertexBuffer vertexBuffer = solid.getVertexBuffer();
        Mat4 model = solid.getModel();

        Point2D[] projected = new Point2D[vertexBuffer.size()];
        for (int i = 0; i < vertexBuffer.size(); i++) {
            projected[i] = viewport.toWindow(vertexBuffer.get(i).mul(model));
        }

        for (int i = 0; i < indexBuffer.size(); i += 2) {
            Point2D p1 = projected[indexBuffer.get(i)];
            Point2D p2 = projected[indexBuffer.get(i + 1)];
            lineRasterizer.rasterize(p1, p2, color);
        }
    }

    @Override
    public void render(Solid solid, Viewport viewport, Color color) {
        render(solid, viewport, color.getRGB());
    }

    @Override
    public void render(Iterable<? extends Solid> solids, Viewport viewport, int color) {
        for (Solid solid : solids) {
            render(solid, viewport, color);
        }
    }

    @Override
    public void render(Iterable<? extends Solid> solids, Viewport viewport, Color color) {
        render(solids, viewport, color.getRGB());
    }

    @Override
    public void renderTransformed(Solid solid, Viewport viewport, Camera camera, Mat4 projection, int color) {
        IndexBuffer indexBuffer = solid.getIndexBuffer();
        VertexBuffer vertexBuffer = solid.getVertexBuffer();
        Mat4 mvp = solid.getModel().mul(camera.getViewMatrix()).mul(projection);

        Point3D[] transformed = new Point3D[vertexBuffer.size()];
        for (int i = 0; i < vertexBuffer.size(); i++) {
            transformed[i] = vertexBuffer.get(i).mul(mvp);
        }

        for (int i = 0; i < indexBuffer.size(); i += 2) {
            Point3D[] clipped = clipEdge(
                transformed[indexBuffer.get(i)],
                transformed[indexBuffer.get(i + 1)]
            );
            if (clipped == null) {
                continue;
            }
            Point2D p1 = viewport.toWindow(clipped[0]);
            Point2D p2 = viewport.toWindow(clipped[1]);
            lineRasterizer.rasterize(p1, p2, color);
        }
    }

    @Override
    public void renderTransformed(Solid solid, Viewport viewport, Camera camera, Mat4 projection, Color color) {
        renderTransformed(solid, viewport, camera, projection, color.getRGB());
    }

    @Override
    public void renderTransformed(Iterable<? extends Solid> solids, Viewport viewport, Camera camera, Mat4 projection, int color) {
        for (Solid solid : solids) {
            renderTransformed(solid, viewport, camera, projection, color);
        }
    }

    @Override
    public void renderTransformed(Iterable<? extends Solid> solids, Viewport viewport, Camera camera, Mat4 projection, Color color) {
        renderTransformed(solids, viewport, camera, projection, color.getRGB());
    }

    public static Point3D[] clipEdge(Point3D a, Point3D b) {
        double tMin = 0.0;
        double tMax = 1.0;

        double[] da = {
            a.getX() + a.getW(),
            a.getW() - a.getX(),
            a.getY() + a.getW(),
            a.getW() - a.getY(),
            a.getZ(),
            a.getW() - a.getZ()
        };
        double[] db = {
            b.getX() + b.getW(),
            b.getW() - b.getX(),
            b.getY() + b.getW(),
            b.getW() - b.getY(),
            b.getZ(),
            b.getW() - b.getZ()
        };

        for (int i = 0; i < 6; i++) {
            double d1 = da[i];
            double d2 = db[i];
            if (d1 < 0.0 && d2 < 0.0) {
                return null;
            }
            if (d1 < 0.0) {
                double t = d1 / (d1 - d2);
                if (t > tMin) {
                    tMin = t;
                }
            } else if (d2 < 0.0) {
                double t = d1 / (d1 - d2);
                if (t < tMax) {
                    tMax = t;
                }
            }
            if (tMin > tMax) {
                return null;
            }
        }

        Point3D clippedA = lerp(a, b, tMin);
        Point3D clippedB = lerp(a, b, tMax);
        if (clippedA.getW() <= EPSILON || clippedB.getW() <= EPSILON) {
            return null;
        }
        return new Point3D[]{clippedA, clippedB};
    }

    private static Point3D lerp(Point3D a, Point3D b, double t) {
        return new Point3D(
            a.getX() + t * (b.getX() - a.getX()),
            a.getY() + t * (b.getY() - a.getY()),
            a.getZ() + t * (b.getZ() - a.getZ()),
            a.getW() + t * (b.getW() - a.getW())
        );
    }

}
