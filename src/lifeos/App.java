package lifeos;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import lifeos.view.LoginFrame;

// 模块负责人：组长（总体架构 / 程序入口 / 三层装配）
// 入口只负责启动界面；业务在 service、数据在 dao，界面在 view，三层分离。
public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // 回退到默认外观
            }
            new LoginFrame().setVisible(true);
        });
    }
}