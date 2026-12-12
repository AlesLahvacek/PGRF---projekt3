package controller;

import view.Canvas;
import view.gui.RadioButton;
import view.gui.Toolbar;

import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.swing.AbstractAction;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;

import graphics.mesh.Axis;
import graphics.mesh.Cone;
import graphics.mesh.Cube;
import graphics.mesh.Pyramid;
import graphics.mesh.Torus;
import graphics.mesh.Solid;
import graphics.rasterizer.GraphicsLineRasterizer;
import graphics.rasterizer.MeshRenderer;
import graphics.rasterizer.WireframeMeshRenderer;
import graphics.viewport.Viewport;
import transforms.Camera;
import transforms.Mat4;
import transforms.Mat4RotX;
import transforms.Mat4RotY;
import transforms.Mat4RotZ;
import transforms.Mat4Scale;
import transforms.Mat4Transl;
import transforms.Point2D;
import transforms.Point3D;

import static java.awt.event.KeyEvent.VK_ADD;
import static java.awt.event.KeyEvent.VK_C;
import static java.awt.event.KeyEvent.VK_DOWN;
import static java.awt.event.KeyEvent.VK_EQUALS;
import static java.awt.event.KeyEvent.VK_ESCAPE;
import static java.awt.event.KeyEvent.VK_I;
import static java.awt.event.KeyEvent.VK_J;
import static java.awt.event.KeyEvent.VK_K;
import static java.awt.event.KeyEvent.VK_L;
import static java.awt.event.KeyEvent.VK_LEFT;
import static java.awt.event.KeyEvent.VK_MINUS;
import static java.awt.event.KeyEvent.VK_O;
import static java.awt.event.KeyEvent.VK_PAGE_DOWN;
import static java.awt.event.KeyEvent.VK_PAGE_UP;
import static java.awt.event.KeyEvent.VK_PLUS;
import static java.awt.event.KeyEvent.VK_R;
import static java.awt.event.KeyEvent.VK_RIGHT;
import static java.awt.event.KeyEvent.VK_SUBTRACT;
import static java.awt.event.KeyEvent.VK_U;
import static java.awt.event.KeyEvent.VK_UP;
import static javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW;
import static javax.swing.KeyStroke.getKeyStroke;

public class Controller {

    private static final Color DEFAULT_COLOR = Color.BLUE;
    private static final Color SELECTED_COLOR = Color.YELLOW;
    private static final double EDGE_PICK_TOLERANCE = 12.0;
    private static final double TRANSLATE_STEP = 0.05;
    private static final double ROTATE_STEP = Math.toRadians(10);
    private static final int ANIMATION_DELAY_MS = 16;
    private static final Mat4 ANIMATION_ROTATION = new Mat4RotZ(Math.toRadians(1.5));
    private static final double SCALE_UP_FACTOR = 1.1;
    private static final double SCALE_DOWN_FACTOR = 1.0 / SCALE_UP_FACTOR;
    private static final double NEAR_CLIP = 0.1;
    private static final double FAR_CLIP = 100.0;

    private final Canvas canvas;
    private final Toolbar toolbar;

    private final List<Solid> solids;
    private final Set<Solid> rotatingSolids = new HashSet<>();
    private final Timer rotationTimer;
    private final List<Axis> axes;
    private final Viewport viewport;
    private final MeshRenderer meshRenderer;
    private final CameraController cameraController;
    private final CurveController curveController;

    private Solid selectedSolid;
    private int lastMouseX;
    private int lastMouseY;
    private boolean draggingSelectedSolid;

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=- Constructors -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= */

    public Controller(Canvas canvas, Toolbar toolbar) {
        this.canvas = canvas;
        this.toolbar = toolbar;

        this.solids = new ArrayList<>();
    // uncomment to display arrow    this.solids.add(new Arrow());
        // render cube, cone, pyramid and torus
        this.solids.add(new Cube());
        this.solids.add(new Cone());
        this.solids.add(new Pyramid());
        this.solids.add(new Torus());
        this.axes = Axis.createAxes();

        this.viewport = new Viewport(canvas.getWidth(), canvas.getHeight());
        this.meshRenderer = new WireframeMeshRenderer(new GraphicsLineRasterizer(canvas.getRaster()));
        this.cameraController = new CameraController(canvas, this::render, NEAR_CLIP, FAR_CLIP);
        this.curveController = new CurveController(this.viewport, canvas.getWidth(), canvas.getHeight());
        this.rotationTimer = new Timer(ANIMATION_DELAY_MS, _ -> stepRotationAnimation());
    }

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=- Initialization -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= */

    public void init() {
        registerCurveOptions();
        registerToolbarActions();
        registerCurvePopupListener();
        registerInputListeners();
        registerResetShortcut();
        render();
    }

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=- Actions -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=- */

    private void showCurveMenu() {
        toolbar.getCurvePopup().show(
                toolbar.getCurveButton(), 0,
                toolbar.getCurveButton().getHeight()
        );
    }

    private void restoreCanvasFocus() {
        SwingUtilities.invokeLater(canvas::requestFocusInWindow);
    }

    private void registerCurveOptions() {
        for (CurveController.Algorithm algorithm : CurveController.Algorithm.values()) {
            toolbar.registerCurveOption(algorithm.getLabel());
        }
        toolbar.setSelectedCurveOption(curveController.getAlgorithm().getLabel());
        updateCurveButtonText();
        updateCreateCurveButtonText();
    }

    private void registerResetShortcut() {
        canvas.getInputMap(WHEN_IN_FOCUSED_WINDOW).put(getKeyStroke(VK_C, 0), "resetScene");
        canvas.getActionMap().put("resetScene", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                resetScene();
            }
        });
    }


    private void registerToolbarActions() {
        toolbar.getResetButton().addActionListener(_ -> resetScene());
        toolbar.getCurveButton().addActionListener(_ -> showCurveMenu());
        toolbar.getCreateCurveButton().addActionListener(_ -> {
            if (curveController.isCreating()) {
                curveController.cancelCreation();
            } else {
                selectedSolid = null;
                draggingSelectedSolid = false;
                curveController.startCreation();
            }
            updateCreateCurveButtonText();
            canvas.requestFocusInWindow();
            render();
        });
        toolbar.getCameraButton().addActionListener(_ -> {
            cameraController.toggleProjection();
            updateCameraButtonText();
            canvas.requestFocusInWindow();
            render();
        });

        toolbar.getAxesCheckBox().addActionListener(_ -> {
            canvas.requestFocusInWindow();
            render();
        });

        for (CurveController.Algorithm algorithm : CurveController.Algorithm.values()) {
            RadioButton option = toolbar.getCurveOptions().get(algorithm.getLabel());
            if (option != null) {
                option.addActionListener(_ -> {
                    curveController.setAlgorithm(algorithm);
                    toolbar.setSelectedCurveOption(algorithm.getLabel());
                    updateCurveButtonText();
                    render();
                });
            }
        }
    }

    private void updateCurveButtonText() {
        toolbar.getCurveButton().setText("Křivka: " + curveController.getAlgorithm().getLabel() + "  ▾");
    }

    private void updateCreateCurveButtonText() {
        if (curveController.isCreating()) {
            toolbar.getCreateCurveButton().setText("Zrušit zadávání");
            toolbar.getCreateCurveButton().setToolTipText("Zrušit zadávání bodů křivky (Esc)");
        } else {
            toolbar.getCreateCurveButton().setText("Nová křivka");
            toolbar.getCreateCurveButton().setToolTipText("Vyberte 2 koncové vrcholy tělesa a 2 body pro křivení");
        }
    }

    private void updateCameraButtonText() {
        toolbar.getCameraButton().setText(
            cameraController.isPerspective() ? "Perspektivní projekce" : "Pravoúhlá projekce"
        );
    }

    private void registerInputListeners() {
        canvas.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == VK_ESCAPE && curveController.isCreating()) {
                    curveController.cancelCreation();
                    updateCreateCurveButtonText();
                    render();
                    return;
                }
                boolean handled = cameraController.handleKeyPressed(e.getKeyCode());
                if (!handled && !curveController.isCreating()) {
                    handled = handleSelectedSolidKey(e);
                }
                if (handled) {
                    render();
                }
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (curveController.handleMouseMoved(
                        e.getX(),
                        e.getY(),
                        solids,
                        cameraController.getCamera(),
                        cameraController.getProjection()
                )) {
                    render();
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                canvas.requestFocusInWindow();
                lastMouseX = e.getX();
                lastMouseY = e.getY();

                if (curveController.isCreating()) {
                    draggingSelectedSolid = false;
                    if (SwingUtilities.isLeftMouseButton(e)) {
                        if (curveController.handleLeftClick(
                                e.getX(),
                                e.getY(),
                                solids,
                                cameraController.getCamera(),
                                cameraController.getProjection()
                        )) {
                            updateCreateCurveButtonText();
                            render();
                        }
                    } else {
                        cameraController.mousePressed(e);
                    }
                    return;
                }

                if (SwingUtilities.isLeftMouseButton(e)) {
                    selectedSolid = findSolidAt(e.getX(), e.getY());
                    draggingSelectedSolid = (selectedSolid != null);
                } else {
                    draggingSelectedSolid = false;
                }
                if (!draggingSelectedSolid) {
                    cameraController.mousePressed(e);
                }
                render();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                draggingSelectedSolid = false;
                cameraController.mouseReleased(e);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (curveController.isCreating()) {
                    if (!SwingUtilities.isLeftMouseButton(e)) {
                        cameraController.mouseDragged(e);
                    }
                    return;
                }
                if (draggingSelectedSolid && selectedSolid != null && canvas.getWidth() > 1 && canvas.getHeight() > 1) {
                    double dx = 2.0 * (e.getX() - lastMouseX) / (canvas.getWidth() - 1);
                    double dy = -2.0 * (e.getY() - lastMouseY) / (canvas.getHeight() - 1);
                    translateSelectedInCameraPlane(dx, dy);
                    lastMouseX = e.getX();
                    lastMouseY = e.getY();
                    render();
                } else {
                    cameraController.mouseDragged(e);
                }
            }
        };

        canvas.addMouseListener(mouse);
        canvas.addMouseMotionListener(mouse);
        canvas.addMouseWheelListener(e -> {
            if (curveController.isCreating()) {
                if (curveController.handleMouseWheel(
                        e.getWheelRotation(),
                        cameraController.getCamera(),
                        cameraController.getProjection()
                )) {
                    render();
                }
                return;
            }
            if (selectedSolid != null && e.getWheelRotation() != 0) {
                scaleSelected(e.getWheelRotation() < 0 ? SCALE_UP_FACTOR : SCALE_DOWN_FACTOR);
                render();
            }
        });
    }

    private boolean handleSelectedSolidKey(KeyEvent e) {
        if (selectedSolid == null) {
            return false;
        }
        switch (e.getKeyCode()) {
            case VK_LEFT -> translateSelected(-TRANSLATE_STEP, 0.0, 0.0);
            case VK_RIGHT -> translateSelected(TRANSLATE_STEP, 0.0, 0.0);
            case VK_UP -> translateSelected(0.0, TRANSLATE_STEP, 0.0);
            case VK_DOWN -> translateSelected(0.0, -TRANSLATE_STEP, 0.0);
            case VK_PAGE_UP -> translateSelected(0.0, 0.0, TRANSLATE_STEP);
            case VK_PAGE_DOWN -> translateSelected(0.0, 0.0, -TRANSLATE_STEP);
            case VK_I -> rotateSelected(new Mat4RotX(ROTATE_STEP));
            case VK_K -> rotateSelected(new Mat4RotX(-ROTATE_STEP));
            case VK_J -> rotateSelected(new Mat4RotY(ROTATE_STEP));
            case VK_L -> rotateSelected(new Mat4RotY(-ROTATE_STEP));
            case VK_U -> rotateSelected(new Mat4RotZ(ROTATE_STEP));
            case VK_O -> rotateSelected(new Mat4RotZ(-ROTATE_STEP));
            case VK_R -> toggleSelectedRotation();
            case VK_ADD, VK_PLUS, VK_EQUALS -> scaleSelected(SCALE_UP_FACTOR);
            case VK_SUBTRACT, VK_MINUS -> scaleSelected(SCALE_DOWN_FACTOR);
            default -> {
                char ch = e.getKeyChar();
                if (ch == '+') {
                    scaleSelected(SCALE_UP_FACTOR);
                } else if (ch == '-') {
                    scaleSelected(SCALE_DOWN_FACTOR);
                } else {
                    return false;
                }
            }
        }
        return true;
    }

    private void translateSelected(double dx, double dy, double dz) {
        selectedSolid.setModel(selectedSolid.getModel().mul(new Mat4Transl(dx, dy, dz)));
        curveController.onSolidTransformed(selectedSolid);
    }

    private void translateSelectedInCameraPlane(double dx, double dy) {
        Mat4 view = cameraController.getCamera().getViewMatrix();
        double wx = view.get(0, 0) * dx + view.get(0, 1) * dy;
        double wy = view.get(1, 0) * dx + view.get(1, 1) * dy;
        double wz = view.get(2, 0) * dx + view.get(2, 1) * dy;
        translateSelected(wx, wy, wz);
    }

    private void rotateSelected(Mat4 rotation) {
        applyAroundCenter(selectedSolid, rotation);
    }

    private void scaleSelected(double factor) {
        applyAroundCenter(selectedSolid, new Mat4Scale(factor));
    }

    private void toggleSelectedRotation() {
        if (!rotatingSolids.remove(selectedSolid)) {
            rotatingSolids.add(selectedSolid);
        }
        selectedSolid = null;
        draggingSelectedSolid = false;
        if (rotatingSolids.isEmpty()) {
            rotationTimer.stop();
        } else if (!rotationTimer.isRunning()) {
            rotationTimer.start();
        }
    }

    private void stepRotationAnimation() {
        for (Solid solid : rotatingSolids) {
            applyAroundCenter(solid, ANIMATION_ROTATION);
        }
        render();
    }

    private void applyAroundCenter(Solid solid, Mat4 transform) {
        Point3D center = solid.getCenter().mul(solid.getModel());
        double cx = center.getX();
        double cy = center.getY();
        double cz = center.getZ();
        Mat4 updated = solid.getModel()
                .mul(new Mat4Transl(-cx, -cy, -cz))
                .mul(transform)
                .mul(new Mat4Transl(cx, cy, cz));
        solid.setModel(updated);
        curveController.onSolidTransformed(solid);
    }

    private Solid findSolidAt(int mouseX, int mouseY) {
        Solid bestEdgeSolid = null;
        double bestEdgeDist = EDGE_PICK_TOLERANCE;
        Solid bestBoxSolid = null;
        double bestBoxCenterDist = Double.POSITIVE_INFINITY;

        Mat4 viewProj = cameraController.getCamera().getViewMatrix().mul(cameraController.getProjection());

        for (Solid solid : solids) {
            var vb = solid.getVertexBuffer();
            var ib = solid.getIndexBuffer();
            Mat4 mvp = solid.getModel().mul(viewProj);

            Point3D[] clipPts = new Point3D[vb.size()];
            for (int i = 0; i < vb.size(); i++) {
                clipPts[i] = vb.get(i).mul(mvp);
            }

            double minX = Double.POSITIVE_INFINITY, maxX = Double.NEGATIVE_INFINITY;
            double minY = Double.POSITIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
            boolean hasVisibleEdge = false;

            for (int i = 0; i < ib.size(); i += 2) {
                Point3D[] clipped = WireframeMeshRenderer.clipEdge(clipPts[ib.get(i)], clipPts[ib.get(i + 1)]);
                if (clipped == null) {
                    continue;
                }
                Point2D p1 = viewport.toWindow(clipped[0]);
                Point2D p2 = viewport.toWindow(clipped[1]);
                hasVisibleEdge = true;

                minX = Math.min(minX, Math.min(p1.getX(), p2.getX()));
                maxX = Math.max(maxX, Math.max(p1.getX(), p2.getX()));
                minY = Math.min(minY, Math.min(p1.getY(), p2.getY()));
                maxY = Math.max(maxY, Math.max(p1.getY(), p2.getY()));

                double dist = distanceToSegment(mouseX, mouseY, p1.getX(), p1.getY(), p2.getX(), p2.getY());
                if (dist <= bestEdgeDist) {
                    bestEdgeDist = dist;
                    bestEdgeSolid = solid;
                }
            }

            if (hasVisibleEdge && mouseX >= minX && mouseX <= maxX && mouseY >= minY && mouseY <= maxY) {
                double cx = (minX + maxX) / 2.0;
                double cy = (minY + maxY) / 2.0;
                double centerDist = Math.hypot(mouseX - cx, mouseY - cy);
                if (centerDist < bestBoxCenterDist) {
                    bestBoxCenterDist = centerDist;
                    bestBoxSolid = solid;
                }
            }
        }

        return bestEdgeSolid != null ? bestEdgeSolid : bestBoxSolid;
    }

    private static double distanceToSegment(double px, double py, double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double lenSq = dx * dx + dy * dy;
        if (lenSq == 0.0) {
            return Math.hypot(px - x1, py - y1);
        }
        double t = Math.max(0.0, Math.min(1.0, ((px - x1) * dx + (py - y1) * dy) / lenSq));
        double projX = x1 + t * dx;
        double projY = y1 + t * dy;
        return Math.hypot(px - projX, py - projY);
    }

    private void registerCurvePopupListener() {
        toolbar.getCurvePopup().addPopupMenuListener(new PopupMenuListener() {
            @Override
            public void popupMenuCanceled(PopupMenuEvent e) {
                restoreCanvasFocus();
            }

            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent e) {

            }

            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {
                restoreCanvasFocus();
            }
        });
    }

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= Rendering -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= */

    private void render() {
        canvas.clear();
        Camera camera = cameraController.getCamera();
        Mat4 projection = cameraController.getProjection();

        if (toolbar.getAxesCheckBox().isSelected()) {
            // Render Z, Y, X so the foreshortened X axis stays visible over Z in the default camera view
            for (int i = axes.size() - 1; i >= 0; i--) {
                Axis axis = axes.get(i);
                meshRenderer.renderTransformed(axis, viewport, camera, projection, axis.getColor());
            }
        }

        for (Solid solid : solids) {
            if (solid != selectedSolid) {
                meshRenderer.renderTransformed(solid, viewport, camera, projection, DEFAULT_COLOR);
            }
        }
        if (selectedSolid != null && solids.contains(selectedSolid)) {
            meshRenderer.renderTransformed(selectedSolid, viewport, camera, projection, SELECTED_COLOR);
        }

        curveController.render(meshRenderer, canvas.getRaster(), solids, camera, projection);

        // TODO (cvičení 10): Rozšiřte scénu alespoň o tři různá tělesa z každé skupiny a respektujte jejich viditelnost.

        // TODO (cvičení 11): Vytvořte bikubickou plochu ze 16 řídicích bodů a vykreslete její síť pomocí compute(u, v).

        // BONUS (cvičení 10): Zobrazte ve středu vybraného tělesa gizmo pro jeho posouvání, otáčení a změnu měřítka.

        canvas.repaint();
    }

    private void resetScene() {
        toolbar.getAxesCheckBox().setSelected(false);

        rotationTimer.stop();
        rotatingSolids.clear();
        solids.forEach(Solid::resetModel);
        curveController.reset();
        toolbar.setSelectedCurveOption(curveController.getAlgorithm().getLabel());
        updateCurveButtonText();
        updateCreateCurveButtonText();
        selectedSolid = null;
        draggingSelectedSolid = false;
        cameraController.reset();
        updateCameraButtonText();
        canvas.requestFocusInWindow();

        render();
    }

}
