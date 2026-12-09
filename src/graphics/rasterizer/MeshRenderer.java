package graphics.rasterizer;

import graphics.mesh.Solid;
import graphics.viewport.Viewport;
import transforms.Camera;
import transforms.Mat4;

import java.awt.Color;

public interface MeshRenderer {

    void render(Solid solid, Viewport viewport, int color);
    void render(Solid solid, Viewport viewport, Color color);
    void render(Iterable<? extends Solid> solids, Viewport viewport, int color);
    void render(Iterable<? extends Solid> solids, Viewport viewport, Color color);

    void renderTransformed(Solid solid, Viewport viewport, Camera camera, Mat4 projection, int color);
    void renderTransformed(Solid solid, Viewport viewport, Camera camera, Mat4 projection, Color color);
    void renderTransformed(Iterable<? extends Solid> solids, Viewport viewport, Camera camera, Mat4 projection, int color);
    void renderTransformed(Iterable<? extends Solid> solids, Viewport viewport, Camera camera, Mat4 projection, Color color);

}
