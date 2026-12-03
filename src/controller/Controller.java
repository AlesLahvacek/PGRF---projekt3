package controller;

import view.Canvas;
import view.gui.CheckBox;
import view.gui.Toolbar;

import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.SwingUtilities;
import javax.swing.event.PopupMenuEvent;
import javax.swing.event.PopupMenuListener;

import graphics.mesh.Cone;
import graphics.mesh.Cube;
import graphics.mesh.Curve;
import graphics.mesh.Pyramid;
import graphics.mesh.Torus;
import graphics.mesh.Solid;
import graphics.rasterizer.GraphicsLineRasterizer;
import graphics.rasterizer.MeshRenderer;
import graphics.rasterizer.WireframeMeshRenderer;
import graphics.viewport.Viewport;
import transforms.Cubic;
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
import static java.awt.event.KeyEvent.VK_RIGHT;
import static java.awt.event.KeyEvent.VK_SUBTRACT;
import static java.awt.event.KeyEvent.VK_U;
import static java.awt.event.KeyEvent.VK_UP;
import static javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW;
import static javax.swing.KeyStroke.getKeyStroke;

public class Controller {

    private static final List<String> SHAPE_NAMES = List.of("Tvar A", "Tvar B", "Tvar C", "Kubika");
    private static final Color DEFAULT_COLOR = Color.BLUE;
    private static final Color SELECTED_COLOR = Color.YELLOW;
    private static final double EDGE_PICK_TOLERANCE = 12.0;
    private static final double TRANSLATE_STEP = 0.05;
    private static final double ROTATE_STEP = Math.toRadians(10);
    private static final double SCALE_UP_FACTOR = 1.1;
    private static final double SCALE_DOWN_FACTOR = 1.0 / SCALE_UP_FACTOR;

    private final Canvas canvas;
    private final Toolbar toolbar;

    private final List<Solid> solids;
    private final Viewport viewport;
    private final MeshRenderer meshRenderer;

    private Solid selectedSolid;
    private int lastMouseX;
    private int lastMouseY;
    private boolean draggingSelectedSolid;
    private Solid coons;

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

        this.viewport = new Viewport(canvas.getWidth(), canvas.getHeight());
        this.meshRenderer = new WireframeMeshRenderer(new GraphicsLineRasterizer(canvas.getRaster()));

        Point3D[] body = {
            new Point3D(0.0, 0.0, 0.0),
            new Point3D(0.0, -0.4, 0.7),
            new Point3D(0.0, 0.4, 0.7),
            new Point3D(0.0, 0.8, 0.0)
        };

        Cubic coon = new Cubic(Cubic.COONS, body);
        Point3D point3d = coon.compute(0.5);

        this.coons = Curve.coons();
    }

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=- Initialization -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= */

    public void init() {
        registerShapeOptions();
        registerToolbarActions();
        registerShapesPopupListener();
        registerInputListeners();
        registerResetShortcut();
        render();
    }

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=- Actions -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=- */

    private void showShapesMenu() {
        toolbar.getShapesPopup().show(
                toolbar.getShapesButton(), 0,
                toolbar.getShapesButton().getHeight()
        );
    }

    private void restoreToolbarFocus() {
        SwingUtilities.invokeLater(toolbar::requestFocusInWindow);
    }

    private void registerShapeOptions() {
        for (String name : SHAPE_NAMES) {
            toolbar.registerShapeOption(name);
        }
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
        toolbar.getShapesButton().addActionListener(_ -> showShapesMenu());
        toolbar.getCameraButton().addActionListener(e -> {
            // TODO (cvičení 10): Přepínejte mezi perspektivní (Mat4PerspRH) a pravoúhlou (Mat4OrthoRH) projekcí.
            // TODO (cvičení 10): Nastavte parametry projekce podle rozměrů canvasu a aktualizujte popisek tlačítka.
            render();
        });

        toolbar.getAxesCheckBox().addActionListener(e -> {
            // TODO (cvičení 10): Podle stavu checkboxu zapínejte nebo vypínejte zobrazení souřadnicových os.
            // TODO (cvičení 10): Osy vykreslujte v barvách X (červená), Y (zelená) a Z (modrá).
            render();
        });

        for (CheckBox option : toolbar.getShapeOptions().values()) {
            option.addActionListener(e -> {
                // TODO (cvičení 10): Podle stavu checkboxu zobrazte nebo skryjte odpovídající těleso či kubiku.
                render();
            });
        }
    }

    private void registerInputListeners() {
        canvas.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                // TODO (cvičení 10): Implementujte pohyb kamery pomocí kláves W/S/A/D (vpřed, vzad, vlevo, vpravo).
                // TODO (cvičení 10): Klávesami Q/E otáčejte kameru doleva a doprava změnou azimutu.
                // TODO (cvičení 10): Klávesami SHIFT/CTRL pohybujte kamerou nahoru a dolů.
                // BONUS (cvičení 10): Přidejte přepínání mezi globálními a lokálními transformacemi.
                if (handleSelectedSolidKey(e)) {
                    render();
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                // TODO (cvičení 10): Ukončete pohyb kamery při uvolnění příslušné klávesy, pokud používáte průběžné ovládání.
            }
        });

        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                canvas.requestFocusInWindow();
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                selectedSolid = findSolidAt(e.getX(), e.getY());
                draggingSelectedSolid = (selectedSolid != null);
                render();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                draggingSelectedSolid = false;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                // TODO (cvičení 10): Vypočítejte změnu polohy myši a upravte azimut a zenit kamery.
                // BONUS (cvičení 10): Umožněte transformaci aktivního tělesa tažením za gizmo.
                if (draggingSelectedSolid && selectedSolid != null && canvas.getWidth() > 1 && canvas.getHeight() > 1) {
                    double dx = 2.0 * (e.getX() - lastMouseX) / (canvas.getWidth() - 1);
                    double dy = -2.0 * (e.getY() - lastMouseY) / (canvas.getHeight() - 1);
                    translateSelected(dx, dy, 0.0);
                    lastMouseX = e.getX();
                    lastMouseY = e.getY();
                    render();
                }
            }
        };

        canvas.addMouseListener(mouse);
        canvas.addMouseMotionListener(mouse);
        canvas.addMouseWheelListener(e -> {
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
    }

    private void rotateSelected(Mat4 rotation) {
        applyAroundSelectedCenter(rotation);
    }

    private void scaleSelected(double factor) {
        applyAroundSelectedCenter(new Mat4Scale(factor));
    }

    private void applyAroundSelectedCenter(Mat4 transform) {
        Point3D center = selectedSolid.getCenter().mul(selectedSolid.getModel());
        double cx = center.getX();
        double cy = center.getY();
        double cz = center.getZ();
        Mat4 updated = selectedSolid.getModel()
                .mul(new Mat4Transl(-cx, -cy, -cz))
                .mul(transform)
                .mul(new Mat4Transl(cx, cy, cz));
        selectedSolid.setModel(updated);
    }

    private Solid findSolidAt(int mouseX, int mouseY) {
        Solid bestEdgeSolid = null;
        double bestEdgeDist = EDGE_PICK_TOLERANCE;
        Solid bestBoxSolid = null;
        double bestBoxCenterDist = Double.POSITIVE_INFINITY;

        for (Solid solid : solids) {
            var vb = solid.getVertexBuffer();
            var ib = solid.getIndexBuffer();
            Mat4 model = solid.getModel();

            Point2D[] screenPts = new Point2D[vb.size()];
            double minX = Double.POSITIVE_INFINITY, maxX = Double.NEGATIVE_INFINITY;
            double minY = Double.POSITIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < vb.size(); i++) {
                Point2D pt = viewport.toWindow(vb.get(i).mul(model));
                screenPts[i] = pt;
                minX = Math.min(minX, pt.getX());
                maxX = Math.max(maxX, pt.getX());
                minY = Math.min(minY, pt.getY());
                maxY = Math.max(maxY, pt.getY());
            }

            for (int i = 0; i < ib.size(); i += 2) {
                Point2D p1 = screenPts[ib.get(i)];
                Point2D p2 = screenPts[ib.get(i + 1)];
                double dist = distanceToSegment(mouseX, mouseY, p1.getX(), p1.getY(), p2.getX(), p2.getY());
                if (dist <= bestEdgeDist) {
                    bestEdgeDist = dist;
                    bestEdgeSolid = solid;
                }
            }

            if (mouseX >= minX && mouseX <= maxX && mouseY >= minY && mouseY <= maxY) {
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

    private void registerShapesPopupListener() {
        toolbar.getShapesPopup().addPopupMenuListener(new PopupMenuListener() {
            @Override
            public void popupMenuCanceled(PopupMenuEvent e) {
                restoreToolbarFocus();
            }

            @Override
            public void popupMenuWillBecomeVisible(PopupMenuEvent e) {

            }

            @Override
            public void popupMenuWillBecomeInvisible(PopupMenuEvent e) {
                restoreToolbarFocus();
            }
        });
    }

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= Rendering -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= */

    private void render() {
        canvas.clear();
        for (Solid solid : solids) {
            if (solid != selectedSolid) {
                meshRenderer.render(solid, viewport, DEFAULT_COLOR);
            }
        }
        if (selectedSolid != null && solids.contains(selectedSolid)) {
            meshRenderer.render(selectedSolid, viewport, SELECTED_COLOR);
        }

       // Kubika(bude fungovat až se dodělá kamera): meshRenderer.renderTransformed(coons, camera, projection, Color.WHITE.getRGB());

        // TODO (cvičení 10): Rozšiřte scénu alespoň o tři různá tělesa z každé skupiny a respektujte jejich viditelnost.
        // TODO (cvičení 10): Aplikujte modelovací, pohledovou a projekční matici. Po perspektivním dělení převeďte vrcholy do NDC.
        // TODO (cvičení 10): Implementujte přísné ořezávání hran v homogenních souřadnicích před perspektivním dělením.
        // TODO (cvičení 10): Podle stavu checkboxu vykreslete osy X (červená), Y (zelená) a Z (modrá).

        // TODO (cvičení 11): Vytvořte Fergusonovu, Bézierovu a Coonsovu kubiku pomocí třídy Cubic a čtyř řídicích bodů.
        // TODO (cvičení 11): Vzorkujte křivky pomocí compute(t) a sousední body propojte úsečkami.
        // TODO (cvičení 11): Vytvořte bikubickou plochu ze 16 řídicích bodů a vykreslete její síť pomocí compute(u, v).

        // BONUS (cvičení 10): Zobrazte ve středu vybraného tělesa gizmo pro jeho posouvání, otáčení a změnu měřítka.

        canvas.repaint();
    }

    private void resetScene() {
        toolbar.getShapeOptions().values().forEach(option -> option.setSelected(false));
        toolbar.getAxesCheckBox().setSelected(false);

        solids.forEach(Solid::resetModel);
        selectedSolid = null;
        draggingSelectedSolid = false;
        canvas.requestFocusInWindow();

        // TODO (cvičení 10): Obnovte výchozí kameru a projekci.

        render();
    }

}
