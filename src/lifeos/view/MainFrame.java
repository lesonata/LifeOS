package lifeos.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.GridLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import lifeos.model.User;
import lifeos.service.SubscriptionService;

// 模块负责人：成员B（主窗口 / 左导航 + 右内容布局）
public class MainFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JLabel totalLabel = new JLabel("本月总支出 ¥ 0.00", SwingConstants.RIGHT);
    private final SubscriptionService subService = new SubscriptionService();

    public MainFrame(User user) {
        super("LifeOS - 个人数字服务与订阅价值分析系统");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(980, 620);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // 顶部标题栏
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(UiTheme.NAV);
        JLabel title = new JLabel("  LifeOS");
        title.setFont(UiTheme.TITLE);
        title.setForeground(Color.WHITE);
        totalLabel.setFont(UiTheme.BOLD);
        totalLabel.setForeground(new Color(134, 239, 172));
        totalLabel.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 18));
        top.add(title, BorderLayout.WEST);
        top.add(totalLabel, BorderLayout.EAST);
        top.setPreferredSize(new java.awt.Dimension(0, 52));
        add(top, BorderLayout.NORTH);

        // 左侧导航
        JPanel nav = new JPanel(new GridLayout(0, 1, 0, 2));
        nav.setBackground(UiTheme.NAV);
        nav.setPreferredSize(new java.awt.Dimension(150, 0));
        JButton bSub = UiTheme.navButton("订阅管理");
        JButton bCat = UiTheme.navButton("分类管理");
        nav.add(bSub);
        nav.add(bCat);
        add(nav, BorderLayout.WEST);

        // 右侧内容（卡片切换）
        content.setBackground(UiTheme.BG);
        Runnable refreshTotal = this::refreshTotal;
        content.add(new SubscriptionPanel(refreshTotal), "sub");
        content.add(new CategoryPanel(), "cat");
        add(content, BorderLayout.CENTER);

        bSub.addActionListener(e -> cards.show(content, "sub"));
        bCat.addActionListener(e -> cards.show(content, "cat"));

        refreshTotal();
    }

    private void refreshTotal() {
        totalLabel.setText(String.format("本月总支出 ¥ %.2f", subService.monthlyTotal()));
    }
}