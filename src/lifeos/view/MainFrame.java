package lifeos.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.time.YearMonth;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import lifeos.model.Subscription;
import lifeos.model.User;
import lifeos.service.ReminderService;
import lifeos.service.SpendService;
import lifeos.service.SubscriptionService;

// 模块负责人：成员B（主窗口 / 左导航 + 右内容布局）
public class MainFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JLabel totalLabel = new JLabel("", SwingConstants.RIGHT);
    private final SubscriptionService subService = new SubscriptionService();
    private final SpendService spendService = new SpendService();
    private final UsagePanel usagePanel = new UsagePanel();
    private final ValuePanel valuePanel = new ValuePanel();
    private final PredictionPanel predictionPanel = new PredictionPanel();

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
        JButton bUsage = UiTheme.navButton("使用记录");
        JButton bSpend = UiTheme.navButton("月度支出");
        JButton bStats = UiTheme.navButton("费用统计");
        JButton bRemind = UiTheme.navButton("续费提醒");
        JButton bCharts = UiTheme.navButton("图表");
        JButton bValue = UiTheme.navButton("价值分析");
        JButton bPred = UiTheme.navButton("预测对比");
        nav.add(bSub);
        nav.add(bCat);
        nav.add(bUsage);
        nav.add(bSpend);
        nav.add(bStats);
        nav.add(bRemind);
        nav.add(bCharts);
        nav.add(bValue);
        nav.add(bPred);
        add(nav, BorderLayout.WEST);

        // 右侧内容（卡片切换）
        content.setBackground(UiTheme.BG);
        Runnable refreshTotal = this::refreshTotal;
        SubscriptionPanel subscriptionPanel = new SubscriptionPanel(refreshTotal);
        CategoryPanel categoryPanel = new CategoryPanel();
        SpendPanel spendPanel = new SpendPanel(refreshTotal);
        StatsPanel statsPanel = new StatsPanel();
        ReminderPanel reminderPanel = new ReminderPanel();
        ChartsPanel chartsPanel = new ChartsPanel();
        content.add(subscriptionPanel, "sub");
        content.add(categoryPanel, "cat");
        content.add(usagePanel, "usage");
        content.add(spendPanel, "spend");
        content.add(statsPanel, "stats");
        content.add(reminderPanel, "remind");
        content.add(chartsPanel, "charts");
        content.add(valuePanel, "value");
        content.add(predictionPanel, "pred");
        add(content, BorderLayout.CENTER);

        bSub.addActionListener(e -> { subscriptionPanel.refresh(); refreshTotal(); cards.show(content, "sub"); });
        bCat.addActionListener(e -> { categoryPanel.refresh(); cards.show(content, "cat"); });
        bUsage.addActionListener(e -> { usagePanel.refresh(); cards.show(content, "usage"); });
        bSpend.addActionListener(e -> { spendPanel.refresh(); refreshTotal(); cards.show(content, "spend"); });
        bStats.addActionListener(e -> { statsPanel.refresh(); cards.show(content, "stats"); });
        bRemind.addActionListener(e -> { reminderPanel.refresh(); cards.show(content, "remind"); });
        bCharts.addActionListener(e -> { chartsPanel.refresh(); cards.show(content, "charts"); });
        bValue.addActionListener(e -> { valuePanel.refresh(); cards.show(content, "value"); });
        bPred.addActionListener(e -> { predictionPanel.refresh(); cards.show(content, "pred"); });

        refreshTotal();
        showReminderPopup();
    }

    // 登录时弹窗提示 7 天内到期订阅（成员B）。
    private void showReminderPopup() {
        SwingUtilities.invokeLater(() -> {
            java.util.List<Subscription> due = new ReminderService().upcoming(7);
            if (due.isEmpty()) return;
            StringBuilder sb = new StringBuilder("以下订阅将在 7 天内续费:\n");
            for (Subscription s : due)
                sb.append("  ").append(s.getName()).append("  ").append(s.getNextRenewal()).append("\n");
            JOptionPane.showMessageDialog(this, sb.toString(), "续费提醒", JOptionPane.WARNING_MESSAGE);
        });
    }

    private void refreshTotal() {
        Double actual = spendService.currentActual();
        if (actual != null) {
            totalLabel.setText(String.format("%s 已登记实际支出 ¥ %.2f", YearMonth.now(), actual));
        } else {
            totalLabel.setText(String.format("%s 生效订阅月均 ¥ %.2f（实际未填）", YearMonth.now(), subService.monthlyTotal()));
        }
    }
}