package lifeos.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import lifeos.model.Subscription;
import lifeos.service.ReminderService;
import lifeos.service.StatsService;
import lifeos.service.SubscriptionService;

// 模块负责人：陈创川（交互界面 / 首页总览仪表盘）
// 登录后默认展示本月已支出、本月待支出、生效订阅数及 7 天内待续费提醒，提供快捷跳转入口。
public class DashboardPanel extends JPanel {
    private final StatsService statsService = new StatsService();
    private final SubscriptionService subService = new SubscriptionService();
    private final ReminderService reminderService = new ReminderService();

    private final JLabel spentVal = new JLabel("¥ 0.00");
    private final JLabel upcomingVal = new JLabel("¥ 0.00");
    private final JLabel activeCountVal = new JLabel("0");
    private final JLabel dueSoonVal = new JLabel("0");
    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"订阅名称", "分类", "续费金额", "周期", "下次续费", "倒计时"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public DashboardPanel(Consumer<String> navigate) {
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        // 顶部 4 张关键指标卡片
        JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 0));
        kpis.setBackground(UiTheme.BG);
        YearMonth now = YearMonth.now();
        kpis.add(UiTheme.kpiCard(now + " 已支出（截至今日）", spentVal, UiTheme.SUCCESS, "本月已到期的订阅扣费"));
        kpis.add(UiTheme.kpiCard(now + " 待支出（尚未到期）", upcomingVal, UiTheme.WARNING, "今天之后到月末的续费"));
        kpis.add(UiTheme.kpiCard("当前生效订阅", activeCountVal, UiTheme.ACCENT, "不含未开始或已结束"));
        kpis.add(UiTheme.kpiCard("7 天内待续费", dueSoonVal, UiTheme.DANGER, "请留意账户余额"));

        // 快捷操作卡片
        JPanel quickCard = UiTheme.cardPanel();
        JLabel qTitle = UiTheme.sectionTitle("快捷操作");
        JPanel qBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        qBtns.setBackground(UiTheme.CARD);
        JButton bAddSub = UiTheme.primaryButton("去管理订阅");
        JButton bUsage = UiTheme.successButton("去记录使用");
        JButton bStats = UiTheme.secondaryButton("看费用统计");
        JButton bCharts = UiTheme.secondaryButton("看图表分析");
        JButton bValue = UiTheme.secondaryButton("看价值分析");
        JButton bRefresh = UiTheme.secondaryButton("刷新总览");
        qBtns.add(bAddSub);
        qBtns.add(bUsage);
        qBtns.add(bStats);
        qBtns.add(bCharts);
        qBtns.add(bValue);
        qBtns.add(bRefresh);
        quickCard.add(qTitle, BorderLayout.NORTH);
        quickCard.add(qBtns, BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setBackground(UiTheme.BG);
        top.add(kpis, BorderLayout.NORTH);
        top.add(quickCard, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        // 下方 7 天内待续费明细卡片
        JPanel tableCard = UiTheme.cardPanel();
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UiTheme.CARD);
        header.add(UiTheme.sectionTitle("未来 7 天待续费订阅"), BorderLayout.WEST);
        header.add(UiTheme.hintLabel("金额均按订阅周期自动计算，无需手动加总"), BorderLayout.EAST);
        UiTheme.styleTable(table);
        tableCard.add(header, BorderLayout.NORTH);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        bAddSub.addActionListener(e -> navigate.accept("sub"));
        bUsage.addActionListener(e -> navigate.accept("usage"));
        bStats.addActionListener(e -> navigate.accept("stats"));
        bCharts.addActionListener(e -> navigate.accept("charts"));
        bValue.addActionListener(e -> navigate.accept("value"));
        bRefresh.addActionListener(e -> refresh());

        refresh();
    }

    public void refresh() {
        YearMonth now = YearMonth.now();
        LocalDate today = LocalDate.now();
        double spent = statsService.spentSoFarForMonth(now);
        double upcoming = statsService.upcomingForMonth(now);

        int activeCount = 0;
        for (Subscription s : subService.list()) {
            if (s.isEffectiveOn(today)) activeCount++;
        }

        List<Subscription> due = reminderService.upcoming(7);
        spentVal.setText(String.format("¥ %.2f", spent));
        upcomingVal.setText(String.format("¥ %.2f", upcoming));
        activeCountVal.setText(activeCount + " 项");
        dueSoonVal.setText(due.size() + " 项");

        model.setRowCount(0);
        for (Subscription s : due) {
            long days = ChronoUnit.DAYS.between(today, s.getNextRenewal());
            String countdown = days == 0 ? "今天到期" : ("剩 " + days + " 天");
            model.addRow(new Object[]{
                s.getName(),
                s.getCategoryName() == null ? "未分类" : s.getCategoryName(),
                String.format("¥ %.2f", s.getPrice()),
                s.getCycle().label,
                s.getNextRenewal(),
                countdown
            });
        }
    }
}
