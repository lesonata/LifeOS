package lifeos.view;

import java.awt.BorderLayout;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToolBar;
import javax.swing.table.DefaultTableModel;
import lifeos.model.Subscription;
import lifeos.service.ReminderService;

// 模块负责人：成员B（续费提醒界面 / 7天到期列表）
public class ReminderPanel extends JPanel {
    private final ReminderService service = new ReminderService();
    private final JLabel hint = new JLabel("未来 7 天内到期订阅");
    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"名称", "价格", "周期", "续费日", "剩余天数"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public ReminderPanel() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG);

        JToolBar bar = new JToolBar();
        bar.setFloatable(false);
        bar.setBackground(UiTheme.BG);
        JButton refresh = UiTheme.actionButton("刷新");
        bar.add(hint);
        bar.add(refresh);
        add(bar, BorderLayout.NORTH);

        table.setRowHeight(26);
        table.setFont(UiTheme.BASE);
        add(new JScrollPane(table), BorderLayout.CENTER);

        refresh.addActionListener(e -> load());
        load();
    }

    public void refresh() { load(); }

    private void load() {
        model.setRowCount(0);
        LocalDate today = LocalDate.now();
        for (Subscription s : service.upcoming(7)) {
            long days = ChronoUnit.DAYS.between(today, s.getNextRenewal());
            model.addRow(new Object[]{
                s.getName(), String.format("%.2f", s.getPrice()), s.getCycle().label,
                s.getNextRenewal(), days
            });
        }
    }
}