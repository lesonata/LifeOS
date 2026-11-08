package lifeos.view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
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

// 模块负责人：成员B（登录界面）
// 校验逻辑在 service.AuthService（成员A）。
public class LoginFrame extends JFrame {
    private final JTextField username = new JTextField("admin", 15);
    private final JPasswordField password = new JPasswordField(15);
    private final AuthService authService = new AuthService();

    public LoginFrame() {
        super("LifeOS - 登录");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(380, 240);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        JLabel title = new JLabel("LifeOS 订阅价值分析", SwingConstants.CENTER);
        title.setFont(UiTheme.TITLE);
        title.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 0, 8, 0));
        add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(2, 2, 8, 12));
        UiTheme.pad(form);
        form.add(new JLabel("账号:"));
        form.add(username);
        form.add(new JLabel("密码:"));
        form.add(password);
        add(form, BorderLayout.CENTER);

        JButton login = UiTheme.actionButton("登 录");
        JPanel south = new JPanel();
        south.setBackground(UiTheme.BG);
        south.add(login);
        add(south, BorderLayout.SOUTH);

        login.addActionListener(e -> doLogin());
        getRootPane().setDefaultButton(login);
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