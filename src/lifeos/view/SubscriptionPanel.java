package lifeos.view;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.table.DefaultTableModel;
import lifeos.model.Category;
import lifeos.model.Cycle;
import lifeos.model.Subscription;
import lifeos.service.CategoryService;
import lifeos.service.SubscriptionService;

// 模块负责人：成员B（订阅管理界面 / 表单 / 表格刷新）
// 业务校验与续费推算在 service（成员A）+ util.DateUtil（组长）。
public class SubscriptionPanel extends JPanel {
    private final SubscriptionService service = new SubscriptionService();
    private final CategoryService categoryService = new CategoryService();
    private final Runnable refreshTotal;
    private List<Subscription> current;

    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"ID", "名称", "分类", "价格", "周期", "起始日", "下次续费", "结束日"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public SubscriptionPanel(Runnable refreshTotal) {
        this.refreshTotal = refreshTotal;
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG);

        JToolBar bar = new JToolBar();
        bar.setFloatable(false);
        bar.setBackground(UiTheme.BG);
        JButton add = UiTheme.actionButton("新增订阅");
        JButton edit = UiTheme.actionButton("编辑");
        JButton del = UiTheme.actionButton("删除");
        JButton refresh = UiTheme.actionButton("刷新");
        bar.add(add); bar.add(edit); bar.add(del); bar.add(refresh);
        add(bar, BorderLayout.NORTH);

        table.setRowHeight(28);
        table.setFont(UiTheme.BASE);
        add(new JScrollPane(table), BorderLayout.CENTER);

        add.addActionListener(e -> openForm(null));
        edit.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { JOptionPane.showMessageDialog(this, "请先选择一行"); return; }
            openForm(current.get(row));
        });
        del.addActionListener(e -> doDelete());
        refresh.addActionListener(e -> load());
        load();
    }

    public void refresh() { load(); }

    private void load() {
        current = service.list();
        model.setRowCount(0);
        for (Subscription s : current) {
            model.addRow(new Object[]{
                s.getId(), s.getName(), s.getCategoryName(),
                String.format("%.2f", s.getPrice()), s.getCycle().label,
                s.getStartDate(), s.getNextRenewal(),
                s.getEndDate() == null ? "-" : s.getEndDate()
            });
        }
    }

    private void doDelete() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "请先选择一行"); return; }
        int id = current.get(row).getId();
        if (JOptionPane.showConfirmDialog(this, "确认删除该订阅?", "确认", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
            return;
        try {
            service.delete(id);
            load();
            refreshTotal.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    // 新增/编辑共用表单；existing 为 null 表示新增。
    private void openForm(Subscription existing) {
        List<Category> cats = categoryService.list();
        if (cats.isEmpty()) { JOptionPane.showMessageDialog(this, "请先创建分类"); return; }

        JDialog dlg = new JDialog();
        dlg.setTitle(existing == null ? "新增订阅" : "编辑订阅");
        dlg.setModal(true);
        dlg.setSize(380, 340);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout());

        JPanel form = new JPanel(new GridLayout(6, 2, 8, 10));
        UiTheme.pad(form);
        JTextField name = new JTextField(existing == null ? "" : existing.getName());
        JComboBox<Category> cat = new JComboBox<>(cats.toArray(new Category[0]));
        JTextField price = new JTextField(existing == null ? "" : String.valueOf(existing.getPrice()));
        JComboBox<Cycle> cycle = new JComboBox<>(Cycle.values());
        JTextField start = new JTextField(existing == null ? LocalDate.now().toString() : existing.getStartDate().toString());
        JTextField end = new JTextField(existing == null || existing.getEndDate() == null ? "" : existing.getEndDate().toString());
        if (existing != null) {
            for (int i = 0; i < cats.size(); i++) if (cats.get(i).getId() == existing.getCategoryId()) cat.setSelectedIndex(i);
            cycle.setSelectedItem(existing.getCycle());
        }
        form.add(new JLabel("名称:")); form.add(name);
        form.add(new JLabel("分类:")); form.add(cat);
        form.add(new JLabel("价格:")); form.add(price);
        form.add(new JLabel("周期:")); form.add(cycle);
        form.add(new JLabel("起始日(yyyy-MM-dd):")); form.add(start);
        form.add(new JLabel("结束日(留空=长期):")); form.add(end);
        dlg.add(form, BorderLayout.CENTER);

        JPanel south = new JPanel();
        south.setBackground(UiTheme.BG);
        JButton ok = UiTheme.actionButton("保存");
        JButton cancel = UiTheme.actionButton("取消");
        south.add(ok); south.add(cancel);
        dlg.add(south, BorderLayout.SOUTH);

        cancel.addActionListener(e -> dlg.dispose());
        ok.addActionListener(e -> {
            try {
                Subscription s = new Subscription();
                if (existing != null) {
                    s.setId(existing.getId());
                    s.setActive(existing.isActive());
                }
                s.setName(name.getText());
                Category selected = (Category) cat.getSelectedItem();
                s.setCategoryId(selected.getId());
                s.setCategoryName(selected.getName());
                s.setPrice(Double.parseDouble(price.getText().trim()));
                s.setCycle((Cycle) cycle.getSelectedItem());
                s.setStartDate(LocalDate.parse(start.getText().trim()));
                String endText = end.getText().trim();
                s.setEndDate(endText.isEmpty() ? null : LocalDate.parse(endText));
                if (existing == null) service.add(s); else service.update(s);
                dlg.dispose();
                load();
                refreshTotal.run();
            } catch (NumberFormatException nfe) {
                JOptionPane.showMessageDialog(dlg, "价格必须是数字", "错误", JOptionPane.ERROR_MESSAGE);
            } catch (java.time.format.DateTimeParseException dte) {
                JOptionPane.showMessageDialog(dlg, "日期格式应为 yyyy-MM-dd", "错误", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dlg, ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            }
        });
        dlg.setVisible(true);
    }
}