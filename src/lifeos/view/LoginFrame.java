package lifeos.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import lifeos.model.User;
import lifeos.service.AuthService;

// 模块负责人：卢玉松（登录模块 / 界面）
// 校验逻辑在 service.AuthService；界面风格复用 UiTheme。
public class LoginFrame extends JFrame {
    private final JTextField username = new JTextField("admin", 18);
    private final JPasswordField password = new JPasswordField(18);
    private final AuthService authService = new AuthService();

    public LoginFrame() {
        super("LifeOS - 登录");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(460, 360);
        setResizable(false);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UiTheme.BG);

        // 顶部深色标题条
        JPanel header = new JPanel(new GridLayout(2, 1, 0, 4));
        header.setBackground(UiTheme.NAV);
        header.setBorder(BorderFactory.createEmptyBorder(22, 24, 20, 24));
        JLabel title = new JLabel("LifeOS", SwingConstants.CENTER);
        title.setFont(UiTheme.TITLE);
        title.setForeground(java.awt.Color.WHITE);
        JLabel sub = new JLabel("个人数字服务与订阅价值分析系统", SwingConstants.CENTER);
        sub.setFont(UiTheme.SMALL);
        sub.setForeground(UiTheme.NAV_TEXT);
        header.add(title);
        header.add(sub);
        add(header, BorderLayout.NORTH);

        // 中部白色登录卡片
        JPanel centerWrap = new JPanel(new BorderLayout());
        centerWrap.setBackground(UiTheme.BG);
        centerWrap.setBorder(BorderFactory.createEmptyBorder(20, 32, 20, 32));

        JPanel card = UiTheme.cardPanel();
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UiTheme.CARD);
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 4, 6, 4);
        gc.anchor = GridBagConstraints.WEST;

        JLabel uLabel = new JLabel("账号：");
        uLabel.setFont(UiTheme.BOLD);
        uLabel.setForeground(UiTheme.TEXT);
        JLabel pLabel = new JLabel("密码：");
        pLabel.setFont(UiTheme.BOLD);
        pLabel.setForeground(UiTheme.TEXT);

        styleInput(username);
        styleInput(password);

        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        form.add(uLabel, gc);
        gc.gridx = 1; gc.gridy = 0; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL;
        form.add(username, gc);

        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        form.add(pLabel, gc);
        gc.gridx = 1; gc.gridy = 1; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL;
        form.add(password, gc);

        JButton login = UiTheme.primaryButton("登 录");
        login.setPreferredSize(new Dimension(140, 36));
        JPanel btnPanel = new JPanel(new BorderLayout(0, 8));
        btnPanel.setBackground(UiTheme.CARD);
        btnPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        JPanel btnWrap = new JPanel();
        btnWrap.setBackground(UiTheme.CARD);
        btnWrap.add(login);
        JLabel tip = UiTheme.hintLabel("默认演示账号：admin   密码：123456");
        tip.setHorizontalAlignment(SwingConstants.CENTER);
        btnPanel.add(btnWrap, BorderLayout.CENTER);
        btnPanel.add(tip, BorderLayout.SOUTH);

        card.add(form, BorderLayout.CENTER);
        card.add(btnPanel, BorderLayout.SOUTH);
        centerWrap.add(card, BorderLayout.CENTER);
        add(centerWrap, BorderLayout.CENTER);

        login.addActionListener(e -> doLogin());
        getRootPane().setDefaultButton(login);
    }

    private void styleInput(JTextField field) {
        field.setFont(UiTheme.BASE);
        field.setPreferredSize(new Dimension(240, 34));
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiTheme.BORDER, 1),
            BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));
    }

    private void doLogin() {
        try {
            User u = authService.login(username.getText(), new String(password.getPassword()));
            new MainFrame(u).setVisible(true);
            dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "登录失败", JOptionPane.ERROR_MESSAGE);
        }
    }
}
