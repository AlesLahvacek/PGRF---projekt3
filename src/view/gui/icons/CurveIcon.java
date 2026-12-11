package view.gui.icons;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.CubicCurve2D;

import javax.swing.Icon;

public final class CurveIcon implements Icon {

    private static final int SIZE = 16;
    private static final Color ACCENT = new Color(0x78D4C4);

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ACCENT);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new CubicCurve2D.Double(
                x + 2, y + 13,
                x + 2, y + 2,
                x + 14, y + 14,
                x + 14, y + 3
            ));
            g2.fillOval(x + 1, y + 11, 3, 3);
            g2.fillOval(x + 12, y + 2, 3, 3);
        } finally {
            g2.dispose();
        }
    }

    @Override
    public int getIconWidth() {
        return SIZE;
    }

    @Override
    public int getIconHeight() {
        return SIZE;
    }

}

