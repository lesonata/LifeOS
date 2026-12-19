package lifeos.view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.table.DefaultTableModel;
import lifeos.model.Subscription;
import lifeos.model.UsageRecord;
import lifeos.service.SubscriptionService;
import lifeos.service.UsageService;

// 模块负责人：成员B（使用记录界面）
// 主表仅4列；双击订阅名称弹出明细窗口（含返回键）；记一次可编辑日期+时长，保存后次数/时长同步更新。
public class UsagePanel extends JPanel {
    private final UsageService usageService = new UsageService();
    private final SubscriptionService subService = new SubscriptionService();
    private List<Subscription> subs = new ArrayList<>();
    private List<UsageRecord> records = new ArrayList<>();
    private Subscription detailSub;
    private JDialog detailDlg;

    private final DefaultTableModel masterModel = new DefaultTableModel(
        new Object[]{"订阅名称", "使用次数", "最近使用", "总时长(分钟)"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable masterTable = new JTable(masterModel);
    private final DefaultTableModel detailModel = new DefaultTableModel(
        new Object[]{"使用日期", "时长(分钟)"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable detailTable = new JTable(detailModel);

    public UsagePanel() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG);

        JToolBar bar = new JToolBar();
        bar.setFloatable(false);
        bar.setBackground(UiTheme.BG);
        JButton once = UiTheme.actionButton("记一次");
        JButton batch = UiTheme.actionButton("批量补录");
        JButton refresh = UiTheme.actionButton("刷新");
        bar.add(once); bar.add(batch); bar.add(refresh);
        bar.add(new JLabel("  (双击订阅名称查看明细)"));
        add(bar, BorderLayout.NORTH);

        masterTable.setRowHeight(28); masterTable.setFont(UiTheme.BASE);
        add(new JScrollPane(masterTable), BorderLayout.CENTER);

        masterTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    Subscription s = selectedSub();
                    if (s != null) openDetail(s);
                }
            }
        });
        once.addActionListener(e -> {
            Subscription s = selectedSub();
            if (s == null) { JOptionPane.showMessageDialog(this, "请先选择一个订阅"); return; }
            openRecordDialog(s, null);
        });
        batch.addActionListener(e -> doBatch());
        refresh.addActionListener(e -> reloadMaster());
        reloadMaster();
    }

    public void refresh() { reloadMaster(); }

    private void reloadMaster() {
        subs = subService.list();
        masterModel.setRowCount(0);
        for (Subscription s : subs) {
            List<UsageRecord> h = usageService.history(s.getId());
            Object last = h.isEmpty() ? "-" : h.get(0).getUseDate();
            masterModel.addRow(new Object[]{
                s.getName(), usageService.count(s.getId()), last, usageService.totalDuration(s.getId())
            });
        }
    }

    private Subscription selectedSub() {
        int row = masterTable.getSelectedRow();
        return (row < 0 || row >= subs.size()) ? null : subs.get(row);
    }

    private UsageRecord selectedRecord() {
        int row = detailTable.getSelectedRow();
        return (row < 0 || row >= records.size()) ? null : records.get(row);
    }

    private void loadDetail(Subscription s) {
        detailModel.setRowCount(0);
        records = usageService.history(s.getId());
        for (UsageRecord r : records)
            detailModel.addRow(new Object[]{r.getUseDate(), r.getDuration()});
    }

    private void afterChange() {
        reloadMaster();
        if (detailDlg != null && detailDlg.isVisible() && detailSub != null) loadDetail(detailSub);
    }

    // 双击打开的明细窗口，含返回键。
    private void openDetail(Subscription s) {
        detailSub = s;
        detailDlg = new JDialog();
        detailDlg.setTitle(s.getName() + " - 使用明细");
        detailDlg.setModal(true);
        detailDlg.setSize(420, 420);
        detailDlg.setLocationRelativeTo(this);
        detailDlg.setLayout(new BorderLayout());

        detailTable.setRowHeight(26); detailTable.setFont(UiTheme.BASE);
        detailDlg.add(new JScrollPane(detailTable), BorderLayout.CENTER);

        JToolBar db = new JToolBar();
        db.setFloatable(false); db.setBackground(UiTheme.BG);
        JButton add = UiTheme.actionButton("新增记录");
        JButton edit = UiTheme.actionButton("编辑记录");
        JButton del = UiTheme.actionButton("删除记录");
        JButton back = UiTheme.actionButton("返回");
        db.add(add); db.add(edit); db.add(del); db.add(back);
        detailDlg.add(db, BorderLayout.SOUTH);

        add.addActionListener(e -> openRecordDialog(s, null));
        edit.addActionListener(e -> {
            UsageRecord r = selectedRecord();
            if (r == null) { JOptionPane.showMessageDialog(detailDlg, "请选择一条记录"); return; }
            openRecordDialog(s, r);
        });
        del.addActionListener(e -> {
            UsageRecord r = selectedRecord();
            if (r == null) { JOptionPane.showMessageDialog(detailDlg, "请选择一条记录"); return; }
            if (JOptionPane.showConfirmDialog(detailDlg, "确认删除该记录?", "确认", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            try {
                usageService.delete(r.getId());
                afterChange();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(detailDlg, ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            }
        });
        back.addActionListener(e -> detailDlg.dispose());

        loadDetail(s);
        detailDlg.setVisible(true);
    }

    // 新增/编辑共用：可填日期+时长；保存后同步更新次数与总时长。
    private void openRecordDialog(Subscription s, UsageRecord existing) {
        JDialog dlg = new JDialog();
        dlg.setTitle((existing == null ? "记一次 - " : "编辑记录 - ") + s.getName());
        dlg.setModal(true);
        dlg.setSize(320, 180);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridLayout(2, 2, 8, 10));
        UiTheme.pad(form);
        JTextField date = new JTextField(existing == null ? LocalDate.now().toString() : existing.getUseDate().toString());
        JTextField dur = new JTextField(existing == null ? "0" : String.valueOf(existing.getDuration()));
        form.add(new JLabel("日期(yyyy-MM-dd):")); form.add(date);
        form.add(new JLabel("时长(分钟):")); form.add(dur);
        dlg.add(form, BorderLayout.CENTER);
        JPanel south = new JPanel(); south.setBackground(UiTheme.BG);
        JButton ok = UiTheme.actionButton("保存");
        south.add(ok);
        dlg.add(south, BorderLayout.SOUTH);
        ok.addActionListener(e -> {
            try {
                LocalDate d = LocalDate.parse(date.getText().trim());
                int m = Integer.parseInt(dur.getText().trim());
                if (existing == null) usageService.addRecord(s.getId(), d, m);
                else {
                    UsageRecord updated = new UsageRecord(existing.getId(), s.getId(), d, m);
                    usageService.update(updated);
                }
                dlg.dispose();
                afterChange();
            } catch (java.time.format.DateTimeParseException dte) {
                JOptionPane.showMessageDialog(dlg, "日期格式应为 yyyy-MM-dd", "错误", JOptionPane.ERROR_MESSAGE);
            } catch (NumberFormatException nfe) {
                JOptionPane.showMessageDialog(dlg, "时长必须是整数", "错误", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dlg, ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            }
        });
        dlg.setVisible(true);
    }

    private void doBatch() {
        if (subs.isEmpty()) { JOptionPane.showMessageDialog(this, "请先创建订阅"); return; }
        JDialog dlg = new JDialog();
        dlg.setTitle("批量补录（勾选的订阅各记一次）");
        dlg.setModal(true);
        dlg.setSize(320, 400);
        dlg.setLocationRelativeTo(this);
        JPanel box = new JPanel(new GridLayout(0, 1, 4, 4));
        UiTheme.pad(box);
        List<JCheckBox> checks = new ArrayList<>();
        for (Subscription s : subs) {
            JCheckBox cb = new JCheckBox(s.getName());
            cb.setBackground(UiTheme.BG);
            checks.add(cb); box.add(cb);
        }
        dlg.add(new JScrollPane(box), BorderLayout.CENTER);
        JButton ok = UiTheme.actionButton("确认补录");
        JPanel south = new JPanel(); south.setBackground(UiTheme.BG); south.add(ok);
        dlg.add(south, BorderLayout.SOUTH);
        ok.addActionListener(e -> {
            List<Integer> ids = new ArrayList<>();
            for (int i = 0; i < checks.size(); i++) if (checks.get(i).isSelected()) ids.add(subs.get(i).getId());
            if (ids.isEmpty()) {
                JOptionPane.showMessageDialog(dlg, "请至少勾选一个订阅");
                return;
            }
            try {
                usageService.batch(ids);
                dlg.dispose();
                afterChange();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dlg, ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            }
        });
        dlg.setVisible(true);
    }
}