package lifeos.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import lifeos.model.Category;
import lifeos.model.Cycle;
import lifeos.model.Subscription;
import lifeos.service.CategoryService;
import lifeos.service.SubscriptionService;

// 模块负责人：卢玉松（订阅管理模块 / 表单交互与校验）
// 支持新增、双击编辑、删除、状态展示；业务校验在 SubscriptionService，日期推算在 DateUtil。
public class SubscriptionPanel extends JPanel {
    private final SubscriptionService service = new SubscriptionService();
    private final CategoryService categoryService = new CategoryService();
    private final Runnable refreshTotal;
    private List<Subscription> current;

    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"ID", "名称", "分类", "周期价格", "月均成本", "周期", "起始日", "下次续费", "结束日", "状态"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public SubscriptionPanel(Runnable refreshTotal) {
        this.refreshTotal = refreshTotal;
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        // 顶部操作卡片
        JPanel topCard = UiTheme.cardPanel();
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        left.setBackground(UiTheme.CARD);
        JButton add = UiTheme.primaryButton("+ 新增订阅");
        JButton edit = UiTheme.secondaryButton("编辑选中");
        JButton del = UiTheme.dangerButton("删除");
        JButton refresh = UiTheme.secondaryButton("刷新");
        left.add(add);
        left.add(edit);
        left.add(del);
        left.add(refresh);
        topCard.add(left, BorderLayout.WEST);
        topCard.add(UiTheme.hintLabel("提示：双击表格任意行可直接编辑"), BorderLayout.EAST);
        add(topCard, BorderLayout.NORTH);

        // 中部订阅列表卡片
        JPanel tableCard = UiTheme.cardPanel();
        tableCard.add(UiTheme.sectionTitle("全部订阅列表"), BorderLayout.NORTH);
        UiTheme.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(46);
        table.getColumnModel().getColumn(1).setPreferredWidth(140);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        add.addActionListener(e -> openForm(null));
        edit.addActionListener(e -> editSelected());
        del.addActionListener(e -> doDelete());
        refresh.addActionListener(e -> load());
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) editSelected();
            }
        });
        load();
    }

    public void refresh() { load(); }

    private void editSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先选择一条订阅记录");
            return;
        }
        openForm(current.get(row));
    }

    private String statusText(Subscription s) {
        if (!s.isActive()) return "未启用";
        if (s.isEnded()) return "已结束";
        if (s.getStartDate().isAfter(LocalDate.now())) return "未开始";
        return "生效中";
    }

    private void load() {
        current = service.list();
        model.setRowCount(0);
        for (Subscription s : current) {
            model.addRow(new Object[]{
                s.getId(),
                s.getName(),
                s.getCategoryName() == null ? "未分类" : s.getCategoryName(),
                String.format("¥ %.2f", s.getPrice()),
                String.format("¥ %.2f", s.monthlyCost()),
                s.getCycle().label,
                s.getStartDate(),
                s.getNextRenewal() == null ? "-" : s.getNextRenewal(),
                s.getEndDate() == null ? "长期" : s.getEndDate(),
                statusText(s)
            });
        }
    }

    private void doDelete() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先选择要删除的订阅");
            return;
        }
        Subscription target = current.get(row);
        if (JOptionPane.showConfirmDialog(this,
                "确认删除订阅「" + target.getName() + "」及其全部使用记录？",
                "确认删除", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            service.delete(target.getId());
            load();
            refreshTotal.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    // 新增/编辑共用表单；existing 为 null 表示新增。
    private void openForm(Subscription existing) {
        List<Category> cats = categoryService.list();
        if (cats.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请先到「分类管理」创建至少一个分类");
            return;
        }

        JDialog dlg = new JDialog();
        dlg.setTitle(existing == null ? "新增订阅" : "编辑订阅");
        dlg.setModal(true);
        dlg.setSize(420, 380);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout());
        dlg.getContentPane().setBackground(UiTheme.BG);

        JPanel formWrap = new JPanel(new BorderLayout());
        formWrap.setBackground(UiTheme.BG);
        formWrap.setBorder(BorderFactory.createEmptyBorder(14, 16, 8, 16));
        JPanel form = new JPanel(new GridLayout(6, 2, 10, 12));
        form.setBackground(UiTheme.CARD);
        form.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiTheme.BORDER, 1),
            BorderFactory.createEmptyBorder(14, 14, 14, 14)
        ));

        JTextField name = new JTextField(existing == null ? "" : existing.getName());
        JComboBox<Category> cat = new JComboBox<>(cats.toArray(new Category[0]));
        JTextField price = new JTextField(existing == null ? "" : String.valueOf(existing.getPrice()));
        JComboBox<Cycle> cycle = new JComboBox<>(Cycle.values());
        JTextField start = new JTextField(existing == null ? LocalDate.now().toString() : existing.getStartDate().toString());
        JTextField end = new JTextField(existing == null || existing.getEndDate() == null ? "" : existing.getEndDate().toString());

        if (existing != null) {
            for (int i = 0; i < cats.size(); i++) {
                if (cats.get(i).getId() == existing.getCategoryId()) cat.setSelectedIndex(i);
            }
            cycle.setSelectedItem(existing.getCycle());
        }

        for (JTextField f : new JTextField[]{name, price, start, end}) f.setFont(UiTheme.BASE);
        cat.setFont(UiTheme.BASE);
        cycle.setFont(UiTheme.BASE);

        form.add(new JLabel("订阅名称：")); form.add(name);
        form.add(new JLabel("所属分类：")); form.add(cat);
        form.add(new JLabel("周期价格(元)：")); form.add(price);
        form.add(new JLabel("付费周期：")); form.add(cycle);
        form.add(new JLabel("起始日(yyyy-MM-dd)：")); form.add(start);
        form.add(new JLabel("结束日(留空=长期)：")); form.add(end);
        formWrap.add(form, BorderLayout.CENTER);
        dlg.add(formWrap, BorderLayout.CENTER);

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
                JOptionPane.showMessageDialog(dlg, "价格必须是数字", "输入有误", JOptionPane.ERROR_MESSAGE);
            } catch (DateTimeParseException dte) {
                JOptionPane.showMessageDialog(dlg, "日期格式应为 yyyy-MM-dd", "输入有误", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dlg, ex.getMessage(), "保存失败", JOptionPane.ERROR_MESSAGE);
            }
        });
        dlg.setVisible(true);
    }
}
