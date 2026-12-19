package lifeos.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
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
import lifeos.service.StatsService;

// 模块负责人：陈创川（交互界面 / 主窗口框架 / 顶栏当月收支状态）
// 顶部实时展示当月“已支出（已到期）”与“待支出（未到期）”，左侧提供高亮切换导航。
public class MainFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JLabel spentLabel = new JLabel("", SwingConstants.RIGHT);
    private final JLabel upcomingLabel = new JLabel("", SwingConstants.RIGHT);
    private final JLabel monthTag = new JLabel("", SwingConstants.RIGHT);
    private final StatsService statsService = new StatsService();
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final Map<String, Runnable> refreshers = new LinkedHashMap<>();

    public MainFrame(User user) {
        super("LifeOS - 个人数字服务与订阅价值分析系统");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        // 按当前屏幕可用尺寸自适应窗口大小，避免小屏或高缩放下被裁切
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        int winW = Math.max(920, Math.min(1180, screen.width - 80));
        int winH = Math.max(580, Math.min(740, screen.height - 80));
        setSize(winW, winH);
        setMinimumSize(new Dimension(880, 560));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // 顶部标题栏：左侧品牌与用户，右侧当月已支出 / 待支出
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(UiTheme.NAV);
        top.setPreferredSize(new Dimension(0, 56));
        top.setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));

        JPanel leftTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 14));
        leftTop.setBackground(UiTheme.NAV);
        JLabel title = new JLabel("LifeOS");
        title.setFont(UiTheme.TITLE);
        title.setForeground(Color.WHITE);
        String userName = (user == null || user.getUsername() == null) ? "admin" : user.getUsername();
        JLabel userBadge = new JLabel("当前用户：" + userName);
        userBadge.setFont(UiTheme.SMALL);
        userBadge.setForeground(UiTheme.NAV_TEXT);
        JButton logoutBtn = new JButton("退出登录");
        logoutBtn.setFont(UiTheme.SMALL);
        logoutBtn.setForeground(UiTheme.NAV_TEXT);
        logoutBtn.setBackground(new Color(51, 65, 85));
        logoutBtn.setFocusPainted(false);
        logoutBtn.setContentAreaFilled(false);
        logoutBtn.setOpaque(true);
        logoutBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logoutBtn.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(100, 116, 139), 1),
            BorderFactory.createEmptyBorder(3, 10, 3, 10)
        ));
        logoutBtn.addActionListener(e -> doLogout());
        leftTop.add(title);
        leftTop.add(userBadge);
        leftTop.add(logoutBtn);

        JPanel rightTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 16));
        rightTop.setBackground(UiTheme.NAV);
        monthTag.setFont(UiTheme.SMALL);
        monthTag.setForeground(UiTheme.NAV_TEXT);
        spentLabel.setFont(UiTheme.BOLD);
        spentLabel.setForeground(new Color(134, 239, 172));   // 浅绿：当月已支出
        upcomingLabel.setFont(UiTheme.BOLD);
        upcomingLabel.setForeground(new Color(253, 224, 71)); // 浅黄：当月待支出
        rightTop.add(monthTag);
        rightTop.add(spentLabel);
        rightTop.add(upcomingLabel);

        top.add(leftTop, BorderLayout.WEST);
        top.add(rightTop, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // 左侧导航栏
        JPanel navWrap = new JPanel(new BorderLayout());
        navWrap.setBackground(UiTheme.NAV);
        navWrap.setPreferredSize(new Dimension(156, 0));
        JPanel nav = new JPanel(new GridLayout(0, 1, 0, 2));
        nav.setBackground(UiTheme.NAV);
        nav.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));

        addNavButton(nav, "dash", "总览首页");
        addNavButton(nav, "sub", "订阅管理");
        addNavButton(nav, "cat", "分类管理");
        addNavButton(nav, "usage", "使用记录");
        addNavButton(nav, "spend", "月度支出");
        addNavButton(nav, "stats", "费用统计");
        addNavButton(nav, "remind", "续费提醒");
        addNavButton(nav, "charts", "图表分析");
        addNavButton(nav, "value", "价值分析");
        addNavButton(nav, "pred", "预测对比");

        navWrap.add(nav, BorderLayout.NORTH);
        add(navWrap, BorderLayout.WEST);

        // 右侧卡片区
        content.setBackground(UiTheme.BG);
        Runnable refreshHeader = this::refreshTotal;

        DashboardPanel dashboardPanel = new DashboardPanel(this::switchTo);
        SubscriptionPanel subscriptionPanel = new SubscriptionPanel(refreshHeader);
        CategoryPanel categoryPanel = new CategoryPanel();
        UsagePanel usagePanel = new UsagePanel();
        SpendPanel spendPanel = new SpendPanel(refreshHeader);
        StatsPanel statsPanel = new StatsPanel();
        ReminderPanel reminderPanel = new ReminderPanel();
        ChartsPanel chartsPanel = new ChartsPanel();
        ValuePanel valuePanel = new ValuePanel();
        PredictionPanel predictionPanel = new PredictionPanel();

        registerPage("dash", dashboardPanel, dashboardPanel::refresh);
        registerPage("sub", subscriptionPanel, subscriptionPanel::refresh);
        registerPage("cat", categoryPanel, categoryPanel::refresh);
        registerPage("usage", usagePanel, usagePanel::refresh);
        registerPage("spend", spendPanel, spendPanel::refresh);
        registerPage("stats", statsPanel, statsPanel::refresh);
        registerPage("remind", reminderPanel, reminderPanel::refresh);
        registerPage("charts", chartsPanel, chartsPanel::refresh);
        registerPage("value", valuePanel, valuePanel::refresh);
        registerPage("pred", predictionPanel, predictionPanel::refresh);

        add(content, BorderLayout.CENTER);

        switchTo("dash");
        refreshTotal();
        showReminderPopup();
    }

    private void addNavButton(JPanel nav, String key, String text) {
        JButton b = UiTheme.navButton(text);
        b.addActionListener(e -> switchTo(key));
        navButtons.put(key, b);
        nav.add(b);
    }

    private void registerPage(String key, JPanel panel, Runnable refresher) {
        content.add(panel, key);
        refreshers.put(key, refresher);
    }

    // 切换页面并高亮当前导航项，同时刷新页面与顶栏金额
    private void switchTo(String key) {
        Runnable r = refreshers.get(key);
        if (r != null) r.run();
        refreshTotal();
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            UiTheme.setNavActive(entry.getValue(), entry.getKey().equals(key));
        }
        cards.show(content, key);
    }

    // 登录时弹窗提示未来 7 天内到期的订阅
    private void showReminderPopup() {
        SwingUtilities.invokeLater(() -> {
            java.util.List<Subscription> due = new ReminderService().upcoming(7);
            if (due.isEmpty()) return;
            StringBuilder sb = new StringBuilder("以下订阅将在 7 天内续费，请留意：\n\n");
            for (Subscription s : due) {
                sb.append("• ").append(s.getName())
                  .append("  （").append(s.getNextRenewal())
                  .append("，¥ ").append(String.format("%.2f", s.getPrice())).append("）\n");
            }
            JOptionPane.showMessageDialog(this, sb.toString(), "续费提醒", JOptionPane.WARNING_MESSAGE);
        });
    }

    // 退出当前账号并返回登录界面
    private void doLogout() {
        int choice = JOptionPane.showConfirmDialog(this, "确认退出当前账号并返回登录界面？",
            "退出登录", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            new LoginFrame().setVisible(true);
            dispose();
        }
    }

    // 顶栏实时展示当月“已支出（已到期扣费）”与“待支出（本月尚未到期）”
    private void refreshTotal() {
        YearMonth now = YearMonth.now();
        double spent = statsService.spentSoFarForMonth(now);
        double upcoming = statsService.upcomingForMonth(now);
        monthTag.setText(now + "：");
        spentLabel.setText(String.format("已支出 ¥ %.2f", spent));
        upcomingLabel.setText(String.format("待支出 ¥ %.2f", upcoming));
    }
}
