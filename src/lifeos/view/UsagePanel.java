package lifeos.view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToolBar;
import javax.swing.table.DefaultTableModel;
import lifeos.model.Subscription;
import lifeos.model.UsageRecord;
import lifeos.service.SubscriptionService;
import lifeos.service.UsageService;

// 模块负责人：成员B（使用记录界面 / 一键打卡 / 批量补录）
public class UsagePanel extends JPanel {
    private final UsageService usageService = new UsageService();
    private final SubscriptionService subService = new SubscriptionService();
    private final JComboBox<Subscription> combo = new JComboBox<>();
    private final JLabel countLabel = new JLabel("累计次数: 0");
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"使用日期", "时长(分钟)"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public UsagePanel() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG);

        JToolBar bar = new JToolBar();
        bar.setFloatable(false);
        bar.setBackground(UiTheme.BG);
        JButton record = UiTheme.actionButton("记一次");
        JButton batch = UiTheme.actionButton("批量补录");
        bar.add(new JLabel("订阅:"));
        bar.add(combo);
        bar.add(record);
        bar.add(batch);
        bar.add(countLabel);
        add(bar, BorderLayout.NORTH);

        table.setRowHeight(26);
        table.setFont(UiTheme.BASE);
        add(new JScrollPane(table), BorderLayout.CENTER);

        combo.addActionListener(e -> load());
        record.addActionListener(e -> doRecord());
        batch.addActionListener(e -> doBatch());
        reloadCombo();
    }

    private void reloadCombo() {
        combo.removeAllItems();
        for (Subscription s : subService.list()) combo.addItem(s);
        // JComboBox 显示 toString，Subscription 未重写，用渲染器显示名称
        combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(JList<?> list, Object v, int i, boolean sel, boolean focus) {
                super.getListCellRendererComponent(list, v, i, sel, focus);
                if (v instanceof Subscription) setText(((Subscription) v).getName());
                return this;
            }
        });
        load();
    }

    private Subscription selected() { return (Subscription) combo.getSelectedItem(); }

    private void load() {
        model.setRowCount(0);
        Subscription s = selected();
        if (s == null) { countLabel.setText("累计次数: 0"); return; }
        countLabel.setText("累计次数: " + usageService.count(s.getId()));
        for (UsageRecord r : usageService.history(s.getId()))
            model.addRow(new Object[]{r.getUseDate(), r.getDuration()});
    }

    private void doRecord() {
        Subscription s = selected();
        if (s == null) { JOptionPane.showMessageDialog(this, "请先创建订阅"); return; }
        usageService.record(s.getId());
        load();
    }

    private void doBatch() {
        List<Subscription> all = subService.list();
        if (all.isEmpty()) { JOptionPane.showMessageDialog(this, "请先创建订阅"); return; }
        JDialog dlg = new JDialog();
        dlg.setTitle("批量补录（勾选的订阅各记一次）");
        dlg.setModal(true);
        dlg.setSize(320, 400);
        dlg.setLocationRelativeTo(this);
        JPanel box = new JPanel(new GridLayout(0, 1, 4, 4));
        UiTheme.pad(box);
        List<JCheckBox> checks = new ArrayList<>();
        for (Subscription s : all) {
            JCheckBox cb = new JCheckBox(s.getName());
            cb.setBackground(UiTheme.BG);
            checks.add(cb);
            box.add(cb);
        }
        dlg.add(new JScrollPane(box), BorderLayout.CENTER);
        JButton ok = UiTheme.actionButton("确认补录");
        JPanel south = new JPanel(); south.setBackground(UiTheme.BG); south.add(ok);
        dlg.add(south, BorderLayout.SOUTH);
        ok.addActionListener(e -> {
            List<Integer> ids = new ArrayList<>();
            for (int i = 0; i < checks.size(); i++) if (checks.get(i).isSelected()) ids.add(all.get(i).getId());
            usageService.batch(ids);
            dlg.dispose();
            load();
        });
        dlg.setVisible(true);
    }
}