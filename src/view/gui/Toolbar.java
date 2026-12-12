package view.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

import view.gui.icons.CurveIcon;

public final class Toolbar extends JPanel {

    private static final Color DIVIDER = new Color(0x3A3E43);
    private static final Color BACKGROUND = new Color(0x25282C);

    private final Button resetButton;
    private final Button curveButton;
    private final Button createCurveButton;
    private final Button cameraButton;
    private final CheckBox axesCheckBox;
    private final JPopupMenu curvePopup;
    private final JPanel curveOptionsPanel = new JPanel();
    private final ButtonGroup curveButtonGroup = new ButtonGroup();
    private final Map<String, RadioButton> curveOptions = new LinkedHashMap<>();

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=- Constructors -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= */

    public Toolbar() {
        super(new BorderLayout());
        setOpaque(true);
        setFocusable(true);
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, DIVIDER),
            BorderFactory.createEmptyBorder(10, 6, 4, 6)
        ));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        controls.setOpaque(false);

        curveButton = new Button("Křivka  ▾", false);
        curveButton.setOutlineVisible(false);
        curveButton.setIcon(new CurveIcon());
        curveButton.setIconTextGap(7);
        curveButton.setToolTipText("Vyberte algoritmus křivky");
        JPanel curveControl = new JPanel(new BorderLayout());
        curveControl.setOpaque(false);
        curveControl.setBorder(BorderFactory.createEmptyBorder(0, 2, 0, 6));
        curveControl.add(curveButton, BorderLayout.CENTER);
        controls.add(curveControl);

        createCurveButton = new Button("Nová křivka", false);
        createCurveButton.setToolTipText("Vyberte 2 koncové vrcholy tělesa a 2 body pro křivení");
        controls.add(createCurveButton);

        cameraButton = new Button("Perspektivní projekce", false);
        cameraButton.setToolTipText("Nastavení projekce");
        controls.add(cameraButton);

        axesCheckBox = new CheckBox("Osy");
        axesCheckBox.setFont(axesCheckBox.getFont().deriveFont(Font.BOLD, 12f));
        axesCheckBox.setToolTipText("Zobrazit souřadnicové osy");
        controls.add(axesCheckBox);
        add(controls, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        resetButton = new Button("Reset");
        actions.setOpaque(false);
        actions.add(resetButton);
        add(actions, BorderLayout.EAST);

        curvePopup = createCurvePopup();
    }

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=- */

    private JPopupMenu createCurvePopup() {
        JPopupMenu popup = new JPopupMenu();
        popup.setOpaque(true);
        popup.setBackground(BACKGROUND);
        popup.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        JPanel contents = new JPanel(new BorderLayout(0, 8));
        contents.setBackground(BACKGROUND);
        contents.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(DIVIDER),
            BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));

        JLabel title = new JLabel("Algoritmus křivky");
        title.setForeground(Color.WHITE);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        contents.add(title, BorderLayout.NORTH);
        curveOptionsPanel.setOpaque(false);
        curveOptionsPanel.setLayout(new BoxLayout(curveOptionsPanel, BoxLayout.Y_AXIS));
        contents.add(curveOptionsPanel, BorderLayout.CENTER);
        popup.add(contents);
        return popup;
    }

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= Setters -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= */

    public void registerCurveOption(String optionName) {
        RadioButton option = new RadioButton(optionName);
        curveButtonGroup.add(option);
        curveOptions.put(optionName, option);
        curveOptionsPanel.add(option);
        curveOptionsPanel.revalidate();
    }

    public void setSelectedCurveOption(String optionName) {
        RadioButton option = curveOptions.get(optionName);
        if (option != null) {
            option.setSelected(true);
        }
    }

    /* -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= Getters -=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-=-= */

    public Button getCurveButton() {
        return curveButton;
    }

    public Button getCreateCurveButton() {
        return createCurveButton;
    }

    public Button getCameraButton() {
        return cameraButton;
    }

    public Button getResetButton() {
        return resetButton;
    }

    public CheckBox getAxesCheckBox() {
        return axesCheckBox;
    }

    public JPopupMenu getCurvePopup() {
        return curvePopup;
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension preferredSize = super.getPreferredSize();
        preferredSize.height = 56;
        return preferredSize;
    }

    public Map<String, RadioButton> getCurveOptions() {
        return Collections.unmodifiableMap(curveOptions);
    }

}
