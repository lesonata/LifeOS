package lifeos.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import lifeos.model.Subscription;
import lifeos.model.UsageRecord;
import lifeos.service.SubscriptionService;
import lifeos.service.UsageService;

// 模块负责人：陈创川（使用记录模块 / 界面）
// 支持一键记一次（今天+0分钟）、自定义日期时长、批量补录、双击查看与编辑明细。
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
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel topCard = UiTheme.cardPanel();
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        btns.setBackground(UiTheme.CARD);
        JButton quick = UiTheme.successButton("快速 +1（今天）");
        JButton once = UiTheme.primaryButton("记一次（填日期/时长）");
        JButton batch = UiTheme.secondaryButton("批量补录");
        JButton detail = UiTheme.secondaryButton("查看明细");
        JButton refresh = UiTheme.secondaryButton("刷新");
        btns.add(quick);
        btns.add(once);
        btns.add(batch);
        btns.add(detail);
        btns.add(refresh);
        topCard.add(btns, BorderLayout.WEST);
        topCard.add(UiTheme.hintLabel("提示：双击订阅行查看明细"), BorderLayout.EAST);
        add(topCard, BorderLayout.NORTH);

        JPanel tableCard = UiTheme.cardPanel();
        tableCard.add(UiTheme.sectionTitle("订阅使用汇总"), BorderLayout.NORTH);
        UiTheme.styleTable(masterTable);
        tableCard.add(new JScrollPane(masterTable), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        masterTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    Subscription s = selectedSub();
                    if (s != null) openDetail(s);
                }
            }
        });
        quick.addActionListener(e -> {
            Subscription s = selectedSub();
            if (s == null) { JOptionPane.showMessageDialog(this, "请先选择一个订阅"); return; }
            try {
                usageService.record(s.getId());
                reloadMaster();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "记录失败", JOptionPane.ERROR_MESSAGE);
            }
        });
        once.addActionListener(e -> {
            Subscription s = selectedSub();
            if (s == null) { JOptionPane.showMessageDialog(this, "请先选择一个订阅"); return; }
            openRecordDialog(s, null);
        });
        detail.addActionListener(e -> {
            Subscription s = selectedSub();
            if (s == null) { JOptionPane.showMessageDialog(this, "请先选择一个订阅"); return; }
            openDetail(s);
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
        for (UsageRecord r : records) {
            detailModel.addRow(new Object[]{r.getUseDate(), r.getDuration()});
        }
    }

    private void afterChange() {
        reloadMaster();
        if (detailDlg != null && detailDlg.isVisible() && detailSub != null) loadDetail(detailSub);
    }

    // 双击打开的使用明细窗口，支持新增、编辑、删除、返回。
    private void openDetail(Subscription s) {
        detailSub = s;
        detailDlg = new JDialog();
        detailDlg.setTitle(s.getName() + " - 使用明细");
        detailDlg.setModal(true);
        detailDlg.setSize(480, 440);
        detailDlg.setLocationRelativeTo(this);
        detailDlg.setLayout(new BorderLayout(10, 10));
        detailDlg.getContentPane().setBackground(UiTheme.BG);

        JPanel card = UiTheme.cardPanel();
        UiTheme.styleTable(detailTable);
        card.add(UiTheme.sectionTitle(s.getName() + " 的历史记录"), BorderLayout.NORTH);
        card.add(new JScrollPane(detailTable), BorderLayout.CENTER);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(UiTheme.BG);
        wrap.setBorder(BorderFactory.createEmptyBorder(12, 12, 0, 12));
        wrap.add(card, BorderLayout.CENTER);
        detailDlg.add(wrap, BorderLayout.CENTER);

        JPanel db = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        db.setBackground(UiTheme.BG);
        JButton add = UiTheme.primaryButton("新增记录");
        JButton edit = UiTheme.secondaryButton("编辑记录");
        JButton del = UiTheme.dangerButton("删除记录");
        JButton back = UiTheme.secondaryButton("返回");
        db.add(add); db.add(edit); db.add(del); db.add(back);
        detailDlg.add(db, BorderLayout.SOUTH);

        add.addActionListener(e -> openRecordDialog(s, null));
        edit.addActionListener(e -> {
            UsageRecord r = selectedRecord();
            if (r == null) { JOptionPane.showMessageDialog(detailDlg, "请先选择一条记录"); return; }
            openRecordDialog(s, r);
        });
        del.addActionListener(e -> {
            UsageRecord r = selectedRecord();
            if (r == null) { JOptionPane.showMessageDialog(detailDlg, "请先选择一条记录"); return; }
            if (JOptionPane.showConfirmDialog(detailDlg, "确认删除该条使用记录？",
                    "确认删除", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            try {
                usageService.delete(r.getId());
                afterChange();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(detailDlg, ex.getMessage(), "删除失败", JOptionPane.ERROR_MESSAGE);
            }
        });
        back.addActionListener(e -> detailDlg.dispose());

        loadDetail(s);
        detailDlg.setVisible(true);
    }

    // 新增/编辑共用对话框：可填日期与时长；保存后同步刷新主表与明细表。
    private void openRecordDialog(Subscription s, UsageRecord existing) {
        JDialog dlg = new JDialog();
        dlg.setTitle((existing == null ? "记一次 - " : "编辑记录 - ") + s.getName());
        dlg.setModal(true);
        dlg.setSize(430, 240);
        dlg.setMinimumSize(new Dimension(410, 220));
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout());
        dlg.getContentPane().setBackground(UiTheme.BG);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(UiTheme.BG);
        wrap.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UiTheme.CARD);
        form.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiTheme.BORDER, 1),
            BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 4, 6, 4);
        gc.anchor = GridBagConstraints.WEST;

        JTextField date = new JTextField(existing == null ? LocalDate.now().toString() : existing.getUseDate().toString());
        JTextField dur = new JTextField(existing == null ? "0" : String.valueOf(existing.getDuration()));
        for (JTextField f : new JTextField[]{date, dur}) {
            f.setFont(UiTheme.BASE);
            f.setPreferredSize(new Dimension(180, 34));
            f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER, 1),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)
            ));
        }

        JLabel dateLabel = new JLabel("日期(yyyy-MM-dd)：");
        dateLabel.setFont(UiTheme.BOLD);
        dateLabel.setForeground(UiTheme.TEXT);
        JLabel durLabel = new JLabel("时长(分钟)：");
        durLabel.setFont(UiTheme.BOLD);
        durLabel.setForeground(UiTheme.TEXT);

        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        form.add(dateLabel, gc);
        gc.gridx = 1; gc.gridy = 0; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL;
        form.add(date, gc);

        gc.gridx = 0; gc.gridy = 1; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        form.add(durLabel, gc);
        gc.gridx = 1; gc.gridy = 1; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL;
        form.add(dur, gc);

        wrap.add(form, BorderLayout.CENTER);
        dlg.add(wrap, BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        south.setBackground(UiTheme.BG);
        JButton cancel = UiTheme.secondaryButton("取消");
        JButton ok = UiTheme.primaryButton("保存");
        south.add(cancel);
        south.add(ok);
        dlg.add(south, BorderLayout.SOUTH);
        dlg.getRootPane().setDefaultButton(ok);

        cancel.addActionListener(e -> dlg.dispose());
        ok.addActionListener(e -> {
            try {
                LocalDate d = LocalDate.parse(date.getText().trim());
                int m = Integer.parseInt(dur.getText().trim());
                if (existing == null) usageService.addRecord(s.getId(), d, m);
                else usageService.update(new UsageRecord(existing.getId(), s.getId(), d, m));
                dlg.dispose();
                afterChange();
            } catch (DateTimeParseException dte) {
                JOptionPane.showMessageDialog(dlg, "日期格式应为 yyyy-MM-dd", "输入有误", JOptionPane.ERROR_MESSAGE);
            } catch (NumberFormatException nfe) {
                JOptionPane.showMessageDialog(dlg, "时长必须是整数", "输入有误", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dlg, ex.getMessage(), "保存失败", JOptionPane.ERROR_MESSAGE);
            }
        });
        dlg.setVisible(true);
    }

    private void doBatch() {
        if (subs.isEmpty()) { JOptionPane.showMessageDialog(this, "请先创建订阅"); return; }
        JDialog dlg = new JDialog();
        dlg.setTitle("批量补录（勾选的订阅今天各记一次）");
        dlg.setModal(true);
        dlg.setSize(360, 420);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout());
        dlg.getContentPane().setBackground(UiTheme.BG);

        JPanel box = new JPanel(new GridLayout(0, 1, 6, 6));
        box.setBackground(UiTheme.CARD);
        box.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        List<JCheckBox> checks = new ArrayList<>();
        for (Subscription s : subs) {
            JCheckBox cb = new JCheckBox(s.getName());
            cb.setFont(UiTheme.BASE);
            cb.setBackground(UiTheme.CARD);
            checks.add(cb);
            box.add(cb);
        }
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(UiTheme.BG);
        wrap.setBorder(BorderFactory.createEmptyBorder(12, 12, 0, 12));
        wrap.add(new JScrollPane(box), BorderLayout.CENTER);
        dlg.add(wrap, BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        south.setBackground(UiTheme.BG);
        JButton cancel = UiTheme.secondaryButton("取消");
        JButton ok = UiTheme.primaryButton("确认补录");
        south.add(cancel);
        south.add(ok);
        dlg.add(south, BorderLayout.SOUTH);

        cancel.addActionListener(e -> dlg.dispose());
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
                JOptionPane.showMessageDialog(dlg, ex.getMessage(), "补录失败", JOptionPane.ERROR_MESSAGE);
            }
        });
        dlg.setVisible(true);
    }
}
