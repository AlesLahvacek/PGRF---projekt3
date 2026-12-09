package controller;

import transforms.Camera;
import transforms.Mat4;
import transforms.Mat4OrthoRH;
import transforms.Mat4PerspRH;
import transforms.Vec3D;
import view.Canvas;

import java.awt.Point;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public final class CameraController extends MouseAdapter {

    private static final double ORTHO_HEIGHT = 2.5;

    private Camera camera;
    private Point lastPosition;
    private final Canvas canvas;
    private final int width;
    private final int height;
    private final double near;
    private final double far;
    private boolean perspective;
    private Mat4 projection;
    private final Runnable onCameraChanged;

    public CameraController(Canvas canvas, Runnable onCameraChanged, double near, double far) {
        this.canvas = canvas;
        this.onCameraChanged = onCameraChanged;
        this.width = canvas.getRaster().getWidth();
        this.height = canvas.getRaster().getHeight();
        this.near = near;
        this.far = far;
        reset();
    }

    public boolean handleKeyPressed(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_W -> camera = camera.forward(0.1);
            case KeyEvent.VK_S -> camera = camera.backward(0.1);
            case KeyEvent.VK_A -> camera = camera.left(0.1);
            case KeyEvent.VK_D -> camera = camera.right(0.1);
            case KeyEvent.VK_Q -> camera = camera.addAzimuth(-0.05);
            case KeyEvent.VK_E -> camera = camera.addAzimuth(0.05);
            case KeyEvent.VK_SHIFT -> camera = camera.up(0.1);
            case KeyEvent.VK_CONTROL -> camera = camera.down(0.1);
            case KeyEvent.VK_SPACE -> camera = camera.up(0.1);
            default -> {
                return false;
            }
        }
        return true;
    }

    public void reset() {
        camera = new Camera(new Vec3D(-2.3, 0.0, 0.55), 0.0, -0.18, 1.0, true);
        perspective = true;
        projection = createProjection(width, height, near, far, perspective);
    }

    public void toggleProjection() {
        perspective = !perspective;
        projection = createProjection(width, height, near, far, perspective);
    }

    @Override
    public void mousePressed(MouseEvent e) {
        lastPosition = e.getPoint();
        canvas.requestFocusInWindow();
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        if (lastPosition == null) {
            return;
        }

        int deltaX = e.getX() - lastPosition.x;
        int deltaY = e.getY() - lastPosition.y;
        lastPosition = e.getPoint();
        rotate(deltaX, deltaY);
        onCameraChanged.run();
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        lastPosition = null;
    }

    private void rotate(int deltaX, int deltaY) {
        camera = camera.addAzimuth(-deltaX * 0.01).addZenith(-deltaY * 0.01);
    }

    private static Mat4 createProjection(int width, int height, double near, double far, boolean perspective) {
        if (!Double.isFinite(near) || !Double.isFinite(far) || near <= 0.0 || far <= near) {
            throw new IllegalArgumentException("Clipping planes must satisfy 0 < near < far");
        }
        double aspect = (double) width / height;
        if (perspective) {
            return new Mat4PerspRH(Math.toRadians(60.0), 1.0 / aspect, near, far);
        }
        return new Mat4OrthoRH(ORTHO_HEIGHT * aspect, ORTHO_HEIGHT, near, far);
    }

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= Getters -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= */

    public Camera getCamera() {
        return camera;
    }

    public Mat4 getProjection() {
        return projection;
    }

    public boolean isPerspective() {
        return perspective;
    }

}
