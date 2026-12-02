package graphics.rasterizer;

import graphics.buffer.IndexBuffer;
import graphics.buffer.VertexBuffer;
import graphics.mesh.Solid;
import graphics.viewport.Viewport;
import transforms.Mat4;
import transforms.Point2D;

import java.awt.Color;

public final class WireframeMeshRenderer implements MeshRenderer {

    private final LineRasterizer lineRasterizer;

    public WireframeMeshRenderer(LineRasterizer lineRasterizer) {
        this.lineRasterizer = lineRasterizer;
    }
;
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

}
