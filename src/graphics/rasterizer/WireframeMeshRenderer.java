package graphics.rasterizer;

import graphics.buffer.IndexBuffer;
import graphics.buffer.VertexBuffer;
import graphics.mesh.Solid;
import graphics.viewport.Viewport;
import transforms.Point2D;
import transforms.Point3D;

import java.awt.Color;

public final class WireframeMeshRenderer implements MeshRenderer {

    private final LineRasterizer lineRasterizer;

    public WireframeMeshRenderer(LineRasterizer lineRasterizer) {
        this.lineRasterizer = lineRasterizer;
    }

    @Override
    public void render(Iterable<? extends Solid> solids, Viewport viewport, int color) {
        // TODO (cvičení 9): Pro každé těleso (Solid) načtěte vertexový a indexový buffer.
        // TODO (cvičení 9): Indexy zpracovávejte po trojicích, které určují jednotlivé trojúhelníky.
        for (Solid solid : solids) {
            IndexBuffer indexBuffer = solid.getIndexBuffer();
            VertexBuffer vertexBuffer = solid.getVertexBuffer();

            for (int i = 0; i < indexBuffer.size(); i+= 2) {
                Point2D p1 = viewport.toWindow(vertexBuffer.get(indexBuffer.get(i)));
                Point2D p2 = viewport.toWindow(vertexBuffer.get(indexBuffer.get(i + 1)));
                
                lineRasterizer.rasterize(p1, p2, color);
            }
        }


        // TODO (cvičení 9): Pomocí indexů získejte tři vrcholy (Point3D) a převeďte je z NDC do souřadnic okna pomocí viewport.toWindow().
        // TODO (cvičení 9): Vykreslete všechny tři hrany trojúhelníku pomocí lineRasterizer.rasterize().
    }

    @Override
    public void render(Iterable<? extends Solid> solids, Viewport viewport, Color color) {
        render(solids, viewport, color.getRGB());
    }

}
