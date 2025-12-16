package com.lhstack;

import com.intellij.icons.AllIcons;
import com.intellij.notification.Notification;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;
import com.intellij.ui.JBColor;
import com.intellij.ui.JBIntSpinner;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.JBUI;
import com.lhstack.tools.plugins.Helper;
import com.lhstack.tools.plugins.IPlugin;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.Map;

public class PasswordGeneratorPluginImpl implements IPlugin {

    private final Map<String, JComponent> componentCache = new HashMap<>();

    private static final String LOWER_CHARS = "abcdefghijklmnopqrstuvwxyz";
    private static final String UPPER_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String NUMBER_CHARS = "0123456789";
    private static final String SIMILAR_CHARS = "0O1lI";
    private static final String DEFAULT_SPECIAL_CHARS = "~!@#$%^&*()_+-=[]{}|;:,.<>?";

    @Override
    public Icon pluginIcon() {
        return Helper.findIcon("plugin.svg", PasswordGeneratorPluginImpl.class);
    }

    @Override
    public Icon pluginTabIcon() {
        return Helper.findIcon("plugin-tab.svg", PasswordGeneratorPluginImpl.class);
    }

    @Override
    public String pluginName() {
        return "密码生成";
    }

    @Override
    public String pluginDesc() {
        return "生成安全随机密码";
    }

    @Override
    public String pluginVersion() {
        return "0.0.3";
    }

    @Override
    public JComponent createPanel(Project project) {
        return componentCache.computeIfAbsent(project.getLocationHash(), key -> createMainPanel(project));
    }

    private JComponent createMainPanel(Project project) {
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBorder(JBUI.Borders.empty(10));

        // 控件定义
        JBIntSpinner lengthSpinner = new JBIntSpinner(16, 4, 128);
        JCheckBox lowerCheck = new JCheckBox("小写 (a-z)", true);
        JCheckBox upperCheck = new JCheckBox("大写 (A-Z)", true);
        JCheckBox numberCheck = new JCheckBox("数字 (0-9)", true);
        JCheckBox specialCheck = new JCheckBox("特殊字符", false);
        JBTextField specialField = new JBTextField(DEFAULT_SPECIAL_CHARS);
        JCheckBox excludeSimilarCheck = new JCheckBox("排除易混淆 (0O1lI)", true);
        JBIntSpinner countSpinner = new JBIntSpinner(1, 1, 50);
        JLabel strengthLabel = new JLabel("强");
        JPanel strengthBar = createStrengthBar();

        specialField.setEnabled(false);

        // 密码显示区 - 使用 JTextPane 支持居中和文本选择
        JTextPane passwordPane = new JTextPane();
        passwordPane.setEditable(false);
        passwordPane.setFont(new Font("Monospaced", Font.PLAIN, 16));
        passwordPane.setBorder(JBUI.Borders.empty(8));
        
        // 设置居中样式
        StyledDocument doc = passwordPane.getStyledDocument();
        SimpleAttributeSet center = new SimpleAttributeSet();
        StyleConstants.setAlignment(center, StyleConstants.ALIGN_CENTER);
        doc.setParagraphAttributes(0, doc.getLength(), center, false);

        // 双击选中当前行并复制
        passwordPane.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    try {
                        int pos = passwordPane.viewToModel2D(e.getPoint());
                        int start = Utilities.getRowStart(passwordPane, pos);
                        int end = Utilities.getRowEnd(passwordPane, pos);
                        passwordPane.setSelectionStart(start);
                        passwordPane.setSelectionEnd(end);
                        String selectedLine = passwordPane.getText().substring(start, end).trim();
                        if (!selectedLine.isEmpty()) {
                            CopyPasteManager.getInstance().setContents(new StringSelection(selectedLine));
                            new Notification("PasswordGenerator", "复制成功",
                                    "已复制: " + selectedLine, NotificationType.INFORMATION).notify(project);
                        }
                    } catch (BadLocationException ignored) {}
                }
            }
        });
        passwordPane.setToolTipText("双击行可复制该行密码");

        // 配置面板
        JPanel configPanel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = JBUI.insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;

        // 第一行：密码长度
        c.gridx = 0; c.gridy = 0;
        configPanel.add(new JLabel("密码长度:"), c);
        c.gridx = 1; c.gridwidth = 2;
        lengthSpinner.setPreferredSize(new Dimension(70, 26));
        configPanel.add(lengthSpinner, c);
        c.gridx = 3; c.gridwidth = 1;
        strengthLabel.setPreferredSize(new Dimension(40, 26));
        strengthLabel.setFont(strengthLabel.getFont().deriveFont(Font.BOLD));
        strengthLabel.setForeground(new JBColor(new Color(76, 175, 80), new Color(76, 175, 80)));
        configPanel.add(strengthLabel, c);
        c.gridx = 4;
        configPanel.add(strengthBar, c);

        // 第二行：生成数量
        c.gridx = 0; c.gridy = 1; c.gridwidth = 1;
        configPanel.add(new JLabel("生成数量:"), c);
        c.gridx = 1; c.gridwidth = 2;
        countSpinner.setPreferredSize(new Dimension(70, 26));
        configPanel.add(countSpinner, c);

        // 第三行：字符类型标签
        c.gridx = 0; c.gridy = 2; c.gridwidth = 5; c.insets = JBUI.insets(10, 4, 4, 4);
        configPanel.add(new JLabel("包含字符:"), c);

        // 第四行：复选框
        c.gridy = 3; c.gridwidth = 1; c.insets = JBUI.insets(2, 4, 2, 4);
        c.gridx = 0;
        configPanel.add(lowerCheck, c);
        c.gridx = 1;
        configPanel.add(upperCheck, c);
        c.gridx = 2;
        configPanel.add(numberCheck, c);
        c.gridx = 3; c.gridwidth = 2;
        configPanel.add(excludeSimilarCheck, c);

        // 第五行：特殊字符
        c.gridx = 0; c.gridy = 4; c.gridwidth = 1; c.insets = JBUI.insets(2, 4, 2, 4);
        configPanel.add(specialCheck, c);
        c.gridx = 1; c.gridwidth = 4; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1.0;
        specialField.setPreferredSize(new Dimension(200, 26));
        configPanel.add(specialField, c);

        // 使用包装面板实现垂直居中
        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.add(passwordPane);
        JBScrollPane scrollPane = new JBScrollPane(centerWrapper);
        scrollPane.setBorder(JBUI.Borders.customLine(JBColor.border()));

        // 按钮面板
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 6));
        JButton generateButton = new JButton("生成", AllIcons.Actions.Refresh);
        JButton copyButton = new JButton("复制全部", AllIcons.Actions.Copy);
        buttonPanel.add(generateButton);
        buttonPanel.add(copyButton);

        // 刷新动作
        Runnable refreshAction = () -> generatePasswords(lengthSpinner, lowerCheck, upperCheck,
                numberCheck, specialCheck, specialField, excludeSimilarCheck, countSpinner,
                passwordPane, strengthLabel, strengthBar);

        // 事件绑定
        generateButton.addActionListener(e -> refreshAction.run());
        copyButton.addActionListener(e -> {
            String text = passwordPane.getText().trim();
            if (!text.isEmpty()) {
                CopyPasteManager.getInstance().setContents(new StringSelection(text));
                new Notification("PasswordGenerator", "复制成功",
                        "密码已复制到剪贴板", NotificationType.INFORMATION).notify(project);
            }
        });

        lengthSpinner.addChangeListener(e -> refreshAction.run());
        countSpinner.addChangeListener(e -> refreshAction.run());
        specialCheck.addActionListener(e -> {
            specialField.setEnabled(specialCheck.isSelected());
            refreshAction.run();
        });
        lowerCheck.addActionListener(e -> refreshAction.run());
        upperCheck.addActionListener(e -> refreshAction.run());
        numberCheck.addActionListener(e -> refreshAction.run());
        excludeSimilarCheck.addActionListener(e -> refreshAction.run());

        specialField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { if (specialCheck.isSelected()) refreshAction.run(); }
            @Override public void removeUpdate(DocumentEvent e) { if (specialCheck.isSelected()) refreshAction.run(); }
            @Override public void changedUpdate(DocumentEvent e) { if (specialCheck.isSelected()) refreshAction.run(); }
        });

        // 组装
        mainPanel.add(configPanel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        refreshAction.run();
        return mainPanel;
    }

    private JPanel createStrengthBar() {
        JPanel bar = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2d.setColor(getBackground());
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2d.dispose();
            }
        };
        bar.setPreferredSize(new Dimension(50, 6));
        bar.setBackground(new JBColor(new Color(76, 175, 80), new Color(76, 175, 80)));
        bar.setOpaque(false);
        return bar;
    }

    private void generatePasswords(JBIntSpinner lengthSpinner, JCheckBox lowerCheck,
            JCheckBox upperCheck, JCheckBox numberCheck, JCheckBox specialCheck,
            JTextField specialField, JCheckBox excludeSimilarCheck, JBIntSpinner countSpinner,
            JTextPane passwordPane, JLabel strengthLabel, JPanel strengthBar) {

        int length = lengthSpinner.getNumber();
        int count = countSpinner.getNumber();

        StringBuilder charPool = new StringBuilder();
        if (lowerCheck.isSelected()) charPool.append(LOWER_CHARS);
        if (upperCheck.isSelected()) charPool.append(UPPER_CHARS);
        if (numberCheck.isSelected()) charPool.append(NUMBER_CHARS);
        if (specialCheck.isSelected()) charPool.append(specialField.getText());

        if (charPool.length() == 0) {
            setTextCentered(passwordPane, "请至少选择一种字符类型");
            updateStrengthIndicator(0, strengthLabel, strengthBar);
            return;
        }

        String chars = charPool.toString();
        if (excludeSimilarCheck.isSelected()) {
            for (char c : SIMILAR_CHARS.toCharArray()) {
                chars = chars.replace(String.valueOf(c), "");
            }
        }

        if (chars.isEmpty()) {
            setTextCentered(passwordPane, "可用字符不足，请调整选项");
            updateStrengthIndicator(0, strengthLabel, strengthBar);
            return;
        }

        SecureRandom random = new SecureRandom();
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) result.append("\n");
            for (int j = 0; j < length; j++) {
                result.append(chars.charAt(random.nextInt(chars.length())));
            }
        }

        setTextCentered(passwordPane, result.toString());

        int strength = calculateStrength(length, lowerCheck.isSelected(), upperCheck.isSelected(),
                numberCheck.isSelected(), specialCheck.isSelected());
        updateStrengthIndicator(strength, strengthLabel, strengthBar);
    }

    private void setTextCentered(JTextPane pane, String text) {
        pane.setText(text);
        StyledDocument doc = pane.getStyledDocument();
        SimpleAttributeSet center = new SimpleAttributeSet();
        StyleConstants.setAlignment(center, StyleConstants.ALIGN_CENTER);
        doc.setParagraphAttributes(0, doc.getLength(), center, false);
        pane.setCaretPosition(0);
    }

    private int calculateStrength(int length, boolean hasLower, boolean hasUpper,
            boolean hasNumber, boolean hasSpecial) {
        int score = 0;
        if (length >= 8) score++;
        if (length >= 12) score++;
        if (length >= 16) score++;
        if (length >= 24) score++;
        if (hasLower) score++;
        if (hasUpper) score++;
        if (hasNumber) score++;
        if (hasSpecial) score++;
        return Math.min(score, 8);
    }

    private void updateStrengthIndicator(int strength, JLabel label, JPanel bar) {
        String text;
        Color color;
        if (strength <= 2) {
            text = "弱";
            color = new Color(244, 67, 54);
        } else if (strength <= 4) {
            text = "中";
            color = new Color(255, 152, 0);
        } else if (strength <= 6) {
            text = "强";
            color = new Color(76, 175, 80);
        } else {
            text = "极强";
            color = new Color(33, 150, 243);
        }
        label.setText(text);
        label.setForeground(new JBColor(color, color));
        bar.setBackground(new JBColor(color, color));
        bar.repaint();
    }
}
