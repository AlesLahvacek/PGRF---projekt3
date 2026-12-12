package controller;

import graphics.Raster;
import graphics.buffer.IndexBuffer;
import graphics.buffer.VertexBuffer;
import graphics.mesh.Curve;
import graphics.mesh.Solid;
import graphics.rasterizer.MeshRenderer;
import graphics.rasterizer.WireframeMeshRenderer;
import graphics.viewport.Viewport;
import transforms.Camera;
import transforms.Cubic;
import transforms.Mat4;
import transforms.Point2D;
import transforms.Point3D;
import transforms.Vec3D;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.util.List;
import java.util.Objects;

public final class CurveController {

    public enum Algorithm {
        BEZIER("Bézier"),
        COONS("Coons"),
        FERGUSON("Ferguson");

        private final String label;

        Algorithm(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        public Curve createCurve(Point3D endA, Point3D ctrl1, Point3D ctrl2, Point3D endB) {
            return switch (this) {
                case BEZIER -> new Curve(Cubic.BEZIER, new Point3D[]{ endA, ctrl1, ctrl2, endB });
                case COONS -> new Curve(Cubic.COONS, new Point3D[]{ endA, ctrl1, ctrl2, endB });
                case FERGUSON -> new Curve(Cubic.FERGUSON, new Point3D[]{
                    endA, endB, subtract(ctrl1, endA), subtract(endB, ctrl2)
                });
            };
        }
    }

    private enum Step {
        IDLE(""),
        PICK_END_A("Křivka (1/4): Vyberte 1. koncový vrchol tělesa  |  pravé tl. / WASD = kamera, Esc = zrušit"),
        PICK_END_B("Křivka (2/4): Vyberte 2. koncový vrchol tělesa  |  pravé tl. / WASD = kamera, Esc = zrušit"),
        PLACE_CTRL_1("Křivka (3/4): Kliknutím umístěte 1. bod křivení  |  kolečko = hloubka, Esc = zrušit"),
        PLACE_CTRL_2("Křivka (4/4): Kliknutím umístěte 2. bod křivení  |  kolečko = hloubka, Esc = zrušit");

        final String hint;

        Step(String hint) {
            this.hint = hint;
        }

        boolean isPickingEndpoints() {
            return this == PICK_END_A || this == PICK_END_B;
        }

        boolean isPlacingControls() {
            return this == PLACE_CTRL_1 || this == PLACE_CTRL_2;
        }
    }

    private record VertexRef(Solid solid, int vertexIndex) {
        Point3D worldPosition() {
            return solid.getVertexBuffer().get(vertexIndex).mul(solid.getModel());
        }
    }

    private record CurveDefinition(VertexRef endA, VertexRef endB, Point3D ctrl1, Point3D ctrl2) {
        boolean uses(Solid solid) {
            return endA.solid() == solid || endB.solid() == solid;
        }

        Curve build(Algorithm algorithm) {
            return algorithm.createCurve(endA.worldPosition(), ctrl1, ctrl2, endB.worldPosition());
        }
    }

    public static final Algorithm DEFAULT_ALGORITHM = Algorithm.BEZIER;

    private static final double EPSILON = 1e-6;
    private static final double VERTEX_PICK_RADIUS = 16.0;
    private static final double DEPTH_WHEEL_STEP = 0.15;

    private static final Color CURVE_COLOR = Color.WHITE;
    private static final Color PREVIEW_CURVE_COLOR = new Color(0xFFE082);
    private static final Color ACCENT_COLOR = new Color(0x78D4C4);
    private static final Color VERTEX_RING_COLOR = new Color(0x78, 0xD4, 0xC4, 180);
    private static final Color VERTEX_DENSE_COLOR = new Color(0x78, 0xD4, 0xC4, 145);
    private static final Color HOVER_VERTEX_COLOR = new Color(0xFFD54F);
    private static final Color ENDPOINT_COLOR = new Color(0x55EFC4);
    private static final Color CONTROL_POINT_COLOR = new Color(0xFFA94D);
    private static final Color MARKER_OUTLINE_COLOR = new Color(0x202428);
    private static final Color GUIDE_LINE_COLOR = new Color(190, 195, 205, 115);
    private static final Color BANNER_BG = new Color(32, 36, 42, 210);

    private static final Stroke STROKE_BANNER = new BasicStroke(1.2f);
    private static final Stroke STROKE_THIN = new BasicStroke(1.5f);
    private static final Stroke STROKE_RING = new BasicStroke(2.0f);
    private static final Stroke STROKE_EDGE = new BasicStroke(2.2f);
    private static final Stroke STROKE_DASHED = new BasicStroke(
        1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{5f, 4f}, 0f
    );
    private static final Font BANNER_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 12);

    private final Viewport viewport;
    private final int width;
    private final int height;

    private Algorithm algorithm = DEFAULT_ALGORITHM;
    private Step step = Step.IDLE;

    private CurveDefinition committed;
    private Curve committedCurve;

    private VertexRef draftEndA;
    private VertexRef draftEndB;
    private Point3D draftCtrl1;
    private VertexRef hoveredVertex;
    private Point3D hoverControlPoint;
    private double depthOffset;
    private int lastMouseX = -1;
    private int lastMouseY = -1;

    public CurveController(Viewport viewport, int width, int height) {
        this.viewport = viewport;
        this.width = width;
        this.height = height;
    }

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=- Public API -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= */

    public boolean isCreating() {
        return step != Step.IDLE;
    }

    public Algorithm getAlgorithm() {
        return algorithm;
    }

    public void setAlgorithm(Algorithm algorithm) {
        if (algorithm != null) {
            this.algorithm = algorithm;
            rebuildCommittedCurve();
        }
    }

    public void startCreation() {
        resetDraft(Step.PICK_END_A);
    }

    public void cancelCreation() {
        resetDraft(Step.IDLE);
    }

    public void reset() {
        cancelCreation();
        committed = null;
        committedCurve = null;
        algorithm = DEFAULT_ALGORITHM;
    }

    public void onSolidTransformed(Solid solid) {
        if (committed != null && solid != null && committed.uses(solid)) {
            rebuildCommittedCurve();
        }
    }

    public boolean handleMouseMoved(int mouseX, int mouseY, List<Solid> solids, Camera camera, Mat4 projection) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        if (step.isPickingEndpoints()) {
            VertexRef exclude = (step == Step.PICK_END_B) ? draftEndA : null;
            VertexRef next = findNearestVertex(mouseX, mouseY, solids, camera, projection, exclude);
            if (Objects.equals(hoveredVertex, next)) {
                return false;
            }
            hoveredVertex = next;
            return true;
        }
        if (step.isPlacingControls()) {
            hoverControlPoint = unprojectControlPoint(mouseX, mouseY, camera, projection);
            return true;
        }
        return false;
    }

    public boolean handleLeftClick(int mouseX, int mouseY, List<Solid> solids, Camera camera, Mat4 projection) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        return switch (step) {
            case PICK_END_A -> pickEndpoint(mouseX, mouseY, solids, camera, projection, null);
            case PICK_END_B -> pickEndpoint(mouseX, mouseY, solids, camera, projection, draftEndA);
            case PLACE_CTRL_1, PLACE_CTRL_2 -> placeControlPoint(mouseX, mouseY, camera, projection);
            case IDLE -> false;
        };
    }

    public boolean handleMouseWheel(int wheelRotation, Camera camera, Mat4 projection) {
        if (!step.isPlacingControls() || wheelRotation == 0) {
            return false;
        }
        depthOffset += (wheelRotation < 0 ? DEPTH_WHEEL_STEP : -DEPTH_WHEEL_STEP);
        if (lastMouseX >= 0 && lastMouseY >= 0) {
            hoverControlPoint = unprojectControlPoint(lastMouseX, lastMouseY, camera, projection);
        }
        return true;
    }

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=- Rendering -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=- */

    public void render(MeshRenderer meshRenderer, Raster raster, List<Solid> solids, Camera camera, Mat4 projection) {
        if (!isCreating() && committedCurve == null) {
            return;
        }

        Mat4 viewProj = camera.getViewMatrix().mul(projection);
        Graphics2D g2 = raster.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (isCreating()) {
                renderCreationOverlay(g2, meshRenderer, solids, camera, projection, viewProj);
            } else {
                Point3D endA = committed.endA().worldPosition();
                Point3D endB = committed.endB().worldPosition();
                drawControlGuides(g2, endA, committed.ctrl1(), committed.ctrl2(), endB, viewProj);
                meshRenderer.renderTransformed(committedCurve, viewport, camera, projection, CURVE_COLOR);
                drawMarker(g2, endA, viewProj, ENDPOINT_COLOR, 5, true);
                drawMarker(g2, endB, viewProj, ENDPOINT_COLOR, 5, true);
                drawMarker(g2, committed.ctrl1(), viewProj, CONTROL_POINT_COLOR, 4, true);
                drawMarker(g2, committed.ctrl2(), viewProj, CONTROL_POINT_COLOR, 4, true);
            }
        } finally {
            g2.dispose();
        }
    }

    private void renderCreationOverlay(
        Graphics2D g2,
        MeshRenderer meshRenderer,
        List<Solid> solids,
        Camera camera,
        Mat4 projection,
        Mat4 viewProj
    ) {
        if (step.isPickingEndpoints()) {
            if (hoveredVertex != null) {
                highlightIncidentEdges(g2, hoveredVertex, viewProj);
            }
            drawSelectableVertices(g2, solids, viewProj);
            if (draftEndA != null) {
                drawMarker(g2, draftEndA.worldPosition(), viewProj, ENDPOINT_COLOR, 6, true);
            }
            if (hoveredVertex != null) {
                drawMarker(g2, hoveredVertex.worldPosition(), viewProj, HOVER_VERTEX_COLOR, 7, false);
            }
        } else {
            Point3D endA = draftEndA.worldPosition();
            Point3D endB = draftEndB.worldPosition();
            if (step == Step.PLACE_CTRL_1) {
                if (hoverControlPoint != null) {
                    drawGuide(g2, endA, hoverControlPoint, viewProj);
                    drawMarker(g2, hoverControlPoint, viewProj, CONTROL_POINT_COLOR, 5, false);
                }
            } else {
                if (hoverControlPoint != null) {
                    drawControlGuides(g2, endA, draftCtrl1, hoverControlPoint, endB, viewProj);
                    Curve preview = algorithm.createCurve(endA, draftCtrl1, hoverControlPoint, endB);
                    meshRenderer.renderTransformed(preview, viewport, camera, projection, PREVIEW_CURVE_COLOR);
                    drawMarker(g2, hoverControlPoint, viewProj, CONTROL_POINT_COLOR, 5, false);
                } else {
                    drawGuide(g2, endA, draftCtrl1, viewProj);
                }
                drawMarker(g2, draftCtrl1, viewProj, CONTROL_POINT_COLOR, 5, true);
            }
            drawMarker(g2, endA, viewProj, ENDPOINT_COLOR, 6, true);
            drawMarker(g2, endB, viewProj, ENDPOINT_COLOR, 6, true);
        }
        drawStepBanner(g2);
    }

    private void drawSelectableVertices(Graphics2D g2, List<Solid> solids, Mat4 viewProj) {
        g2.setStroke(STROKE_THIN);

        for (Solid solid : solids) {
            VertexBuffer vb = solid.getVertexBuffer();
            Mat4 mvp = solid.getModel().mul(viewProj);
            boolean dense = vb.size() > 32;

            for (int i = 0; i < vb.size(); i++) {
                if (draftEndA != null && solid == draftEndA.solid() && i == draftEndA.vertexIndex()) {
                    continue;
                }
                Point2D screen = projectToScreen(vb.get(i), mvp);
                if (screen == null) {
                    continue;
                }
                int sx = (int) Math.round(screen.getX());
                int sy = (int) Math.round(screen.getY());
                if (dense) {
                    g2.setColor(VERTEX_DENSE_COLOR);
                    g2.fillOval(sx - 2, sy - 2, 4, 4);
                } else {
                    g2.setColor(VERTEX_RING_COLOR);
                    g2.drawOval(sx - 4, sy - 4, 8, 8);
                    g2.setColor(ACCENT_COLOR);
                    g2.fillOval(sx - 2, sy - 2, 4, 4);
                }
            }
        }
    }

    private void highlightIncidentEdges(Graphics2D g2, VertexRef ref, Mat4 viewProj) {
        Solid solid = ref.solid();
        VertexBuffer vb = solid.getVertexBuffer();
        IndexBuffer ib = solid.getIndexBuffer();
        Mat4 mvp = solid.getModel().mul(viewProj);
        int anchorIdx = ref.vertexIndex();
        Point3D anchorClip = vb.get(anchorIdx).mul(mvp);

        g2.setColor(ACCENT_COLOR);
        g2.setStroke(STROKE_EDGE);
        for (int i = 0; i < ib.size(); i += 2) {
            int i1 = ib.get(i);
            int i2 = ib.get(i + 1);
            if (i1 != anchorIdx && i2 != anchorIdx) {
                continue;
            }
            Point3D otherClip = vb.get(i1 == anchorIdx ? i2 : i1).mul(mvp);
            Point3D[] clipped = WireframeMeshRenderer.clipEdge(anchorClip, otherClip);
            if (clipped != null) {
                drawScreenLine(g2, viewport.toWindow(clipped[0]), viewport.toWindow(clipped[1]));
            }
        }
    }

    private void drawControlGuides(
        Graphics2D g2,
        Point3D endA,
        Point3D ctrl1,
        Point3D ctrl2,
        Point3D endB,
        Mat4 viewProj
    ) {
        drawGuide(g2, endA, ctrl1, viewProj);
        if (algorithm != Algorithm.FERGUSON) {
            drawGuide(g2, ctrl1, ctrl2, viewProj);
        }
        drawGuide(g2, ctrl2, endB, viewProj);
    }

    private void drawGuide(Graphics2D g2, Point3D a, Point3D b, Mat4 viewProj) {
        Point3D[] clipped = WireframeMeshRenderer.clipEdge(a.mul(viewProj), b.mul(viewProj));
        if (clipped == null) {
            return;
        }
        g2.setColor(GUIDE_LINE_COLOR);
        g2.setStroke(STROKE_DASHED);
        drawScreenLine(g2, viewport.toWindow(clipped[0]), viewport.toWindow(clipped[1]));
    }

    private void drawMarker(Graphics2D g2, Point3D worldPoint, Mat4 viewProj, Color color, int radius, boolean filled) {
        Point2D screen = projectToScreen(worldPoint, viewProj);
        if (screen == null) {
            return;
        }
        int sx = (int) Math.round(screen.getX());
        int sy = (int) Math.round(screen.getY());
        int diameter = radius * 2;
        if (filled) {
            g2.setColor(color);
            g2.fillOval(sx - radius, sy - radius, diameter, diameter);
            g2.setColor(MARKER_OUTLINE_COLOR);
            g2.setStroke(STROKE_THIN);
            g2.drawOval(sx - radius, sy - radius, diameter, diameter);
        } else {
            g2.setColor(color);
            g2.setStroke(STROKE_RING);
            g2.drawOval(sx - radius, sy - radius, diameter, diameter);
            g2.fillOval(sx - 2, sy - 2, 4, 4);
        }
    }

    private void drawStepBanner(Graphics2D g2) {
        if (step.hint.isEmpty()) {
            return;
        }
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(BANNER_FONT);
        FontMetrics fm = g2.getFontMetrics();
        int padX = 12;
        int padY = 7;
        int boxW = fm.stringWidth(step.hint) + padX * 2;
        int boxH = fm.getHeight() + padY * 2;

        g2.setColor(BANNER_BG);
        g2.fillRoundRect(12, 12, boxW, boxH, 8, 8);
        g2.setColor(ACCENT_COLOR);
        g2.setStroke(STROKE_BANNER);
        g2.drawRoundRect(12, 12, boxW, boxH, 8, 8);

        g2.setColor(Color.WHITE);
        g2.drawString(step.hint, 12 + padX, 12 + padY + fm.getAscent());
    }

    private static void drawScreenLine(Graphics2D g2, Point2D p1, Point2D p2) {
        g2.drawLine(
            (int) Math.round(p1.getX()), (int) Math.round(p1.getY()),
            (int) Math.round(p2.getX()), (int) Math.round(p2.getY())
        );
    }

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=- Helpers -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=- */

    private void resetDraft(Step nextStep) {
        step = nextStep;
        draftEndA = null;
        draftEndB = null;
        draftCtrl1 = null;
        hoveredVertex = null;
        hoverControlPoint = null;
        depthOffset = 0.0;
    }

    private boolean pickEndpoint(int mouseX, int mouseY, List<Solid> solids, Camera camera, Mat4 projection, VertexRef exclude) {
        VertexRef picked = findNearestVertex(mouseX, mouseY, solids, camera, projection, exclude);
        if (picked == null) {
            return false;
        }
        hoveredVertex = null;
        if (step == Step.PICK_END_A) {
            draftEndA = picked;
            step = Step.PICK_END_B;
        } else {
            draftEndB = picked;
            depthOffset = 0.0;
            step = Step.PLACE_CTRL_1;
            hoverControlPoint = unprojectControlPoint(mouseX, mouseY, camera, projection);
        }
        return true;
    }

    private boolean placeControlPoint(int mouseX, int mouseY, Camera camera, Mat4 projection) {
        Point3D point = unprojectControlPoint(mouseX, mouseY, camera, projection);
        if (point == null) {
            return false;
        }
        if (step == Step.PLACE_CTRL_1) {
            draftCtrl1 = point;
            depthOffset = 0.0;
            step = Step.PLACE_CTRL_2;
            hoverControlPoint = unprojectControlPoint(mouseX, mouseY, camera, projection);
        } else {
            committed = new CurveDefinition(draftEndA, draftEndB, draftCtrl1, point);
            rebuildCommittedCurve();
            cancelCreation();
        }
        return true;
    }

    private void rebuildCommittedCurve() {
        committedCurve = (committed != null) ? committed.build(algorithm) : null;
    }

    private VertexRef findNearestVertex(
        int mouseX,
        int mouseY,
        List<Solid> solids,
        Camera camera,
        Mat4 projection,
        VertexRef exclude
    ) {
        Mat4 viewProj = camera.getViewMatrix().mul(projection);
        Point3D excludedWorld = (exclude != null) ? exclude.worldPosition() : null;
        VertexRef best = null;
        double bestDist = VERTEX_PICK_RADIUS;
        double bestDepth = Double.POSITIVE_INFINITY;

        for (Solid solid : solids) {
            VertexBuffer vb = solid.getVertexBuffer();
            Mat4 model = solid.getModel();
            Mat4 mvp = model.mul(viewProj);
            for (int i = 0; i < vb.size(); i++) {
                if (exclude != null && solid == exclude.solid() && i == exclude.vertexIndex()) {
                    continue;
                }
                Point3D clip = vb.get(i).mul(mvp);
                if (!isInsideViewVolume(clip)) {
                    continue;
                }
                Point2D screen = viewport.toWindow(clip);
                double dx = mouseX - screen.getX();
                double dy = mouseY - screen.getY();
                if (Math.abs(dx) > bestDist || Math.abs(dy) > bestDist) {
                    continue;
                }
                double dist = Math.hypot(dx, dy);
                double depth = clip.getZ() / clip.getW();
                if (dist > bestDist || (dist >= bestDist - 1.5 && depth >= bestDepth)) {
                    continue;
                }
                if (excludedWorld != null && samePoint(vb.get(i).mul(model), excludedWorld)) {
                    continue;
                }
                bestDist = dist;
                bestDepth = depth;
                best = new VertexRef(solid, i);
            }
        }
        return best;
    }

    private Point3D unprojectControlPoint(int mouseX, int mouseY, Camera camera, Mat4 projection) {
        if (draftEndA == null || draftEndB == null || width <= 1 || height <= 1) {
            return null;
        }
        Mat4 viewProj = camera.getViewMatrix().mul(projection);
        Mat4 inv = viewProj.inverse().orElse(null);
        if (inv == null) {
            return null;
        }

        Point3D endA = draftEndA.worldPosition();
        Point3D endB = draftEndB.worldPosition();
        Vec3D refWorld = new Vec3D(
            (endA.getX() + endB.getX()) * 0.5,
            (endA.getY() + endB.getY()) * 0.5,
            (endA.getZ() + endB.getZ()) * 0.5
        ).add(camera.getViewVector().mul(depthOffset));

        Point3D refClip = new Point3D(refWorld).mul(viewProj);
        double ndcZ = (refClip.getW() > EPSILON)
            ? Math.max(0.05, Math.min(0.95, refClip.getZ() / refClip.getW()))
            : 0.5;

        double ndcX = 2.0 * mouseX / (width - 1) - 1.0;
        double ndcY = 1.0 - 2.0 * mouseY / (height - 1);

        return new Point3D(ndcX, ndcY, ndcZ).mul(inv).dehomog().map(Point3D::new).orElse(null);
    }

    private Point2D projectToScreen(Point3D point, Mat4 transform) {
        Point3D clip = point.mul(transform);
        return isInsideViewVolume(clip) ? viewport.toWindow(clip) : null;
    }

    private static boolean isInsideViewVolume(Point3D p) {
        double w = p.getW();
        return w > EPSILON
            && p.getX() >= -w && p.getX() <= w
            && p.getY() >= -w && p.getY() <= w
            && p.getZ() >= 0.0 && p.getZ() <= w;
    }

    private static boolean samePoint(Point3D a, Point3D b) {
        return Math.abs(a.getX() - b.getX()) < EPSILON
            && Math.abs(a.getY() - b.getY()) < EPSILON
            && Math.abs(a.getZ() - b.getZ()) < EPSILON;
    }

    private static Point3D subtract(Point3D a, Point3D b) {
        return new Point3D(a.getX() - b.getX(), a.getY() - b.getY(), a.getZ() - b.getZ());
    }

}
