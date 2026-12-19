package lifeos.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import lifeos.model.Subscription;
import lifeos.service.ReminderService;

// 模块负责人：陈创川（续费提醒模块 / 7 天到期列表界面）
public class ReminderPanel extends JPanel {
    private final ReminderService service = new ReminderService();
    private final JLabel summary = new JLabel("未来 7 天内暂无待续费订阅");
    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"订阅名称", "分类", "续费金额", "周期", "下次续费日", "剩余天数"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public ReminderPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel topCard = UiTheme.cardPanel();
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        left.setBackground(UiTheme.CARD);
        summary.setFont(UiTheme.BOLD);
        summary.setForeground(UiTheme.WARNING);
        left.add(summary);
        JButton refresh = UiTheme.primaryButton("刷新提醒");
        topCard.add(left, BorderLayout.WEST);
        topCard.add(refresh, BorderLayout.EAST);
        add(topCard, BorderLayout.NORTH);

        JPanel tableCard = UiTheme.cardPanel();
        tableCard.add(UiTheme.sectionTitle("未来 7 天内即将扣费的订阅"), BorderLayout.NORTH);
        UiTheme.styleTable(table);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        refresh.addActionListener(e -> load());
        load();
    }

    public void refresh() { load(); }

    private void load() {
        model.setRowCount(0);
        LocalDate today = LocalDate.now();
        List<Subscription> due = service.upcoming(7);
        double total = 0;
        for (Subscription s : due) {
            long days = ChronoUnit.DAYS.between(today, s.getNextRenewal());
            String tip = days == 0 ? "今天到期" : (days + " 天后");
            total += s.getPrice();
            model.addRow(new Object[]{
                s.getName(),
                s.getCategoryName() == null ? "未分类" : s.getCategoryName(),
                String.format("¥ %.2f", s.getPrice()),
                s.getCycle().label,
                s.getNextRenewal(),
                tip
            });
        }
        if (due.isEmpty()) {
            summary.setForeground(UiTheme.SUCCESS);
            summary.setText("未来 7 天内没有即将到期的订阅，很清爽。");
        } else {
            summary.setForeground(UiTheme.WARNING);
            summary.setText(String.format("未来 7 天内共有 %d 项订阅待续费，合计 ¥ %.2f", due.size(), total));
        }
    }
}
