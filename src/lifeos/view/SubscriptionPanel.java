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
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import lifeos.model.Category;
import lifeos.model.Cycle;
import lifeos.model.Subscription;
import lifeos.service.CategoryService;
import lifeos.service.SubscriptionService;

// 模块负责人：卢玉松（订阅管理模块 / 表单交互与校验）
// 支持新增、双击编辑、一键取消订阅（设今日为结束日）、删除、关键词搜索与分类/状态筛选。
public class SubscriptionPanel extends JPanel {
    private final SubscriptionService service = new SubscriptionService();
    private final CategoryService categoryService = new CategoryService();
    private final Runnable refreshTotal;
    private List<Subscription> allSubs = new ArrayList<>(); // 数据库全部订阅
    private List<Subscription> current = new ArrayList<>(); // 筛选后展示在表格里的订阅

    private final JTextField searchField = new JTextField(14);
    private final JComboBox<Category> categoryFilter = new JComboBox<>();
    private final JComboBox<String> statusFilter = new JComboBox<>(
        new String[]{"全部状态", "生效中", "未开始", "已结束", "未启用"});
    private final JLabel countHint = UiTheme.hintLabel("共 0 项");
    private boolean loadingFilter = false; // 刷新筛选下拉框时暂停触发筛选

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

        // 顶部卡片：第一行操作按钮，第二行搜索与筛选
        JPanel topCard = UiTheme.cardPanel();
        JPanel rowWrap = new JPanel(new GridLayout(2, 1, 0, 6));
        rowWrap.setBackground(UiTheme.CARD);

        JPanel actionRow = new JPanel(new BorderLayout(8, 0));
        actionRow.setBackground(UiTheme.CARD);
        JPanel leftBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        leftBtns.setBackground(UiTheme.CARD);
        JButton add = UiTheme.primaryButton("+ 新增订阅");
        JButton edit = UiTheme.secondaryButton("编辑选中");
        JButton cancelSub = UiTheme.secondaryButton("设为今日结束");
        cancelSub.setToolTipText("将选中订阅的结束日设为今天，明天起视为已结束");
        JButton del = UiTheme.dangerButton("删除");
        JButton refresh = UiTheme.secondaryButton("刷新");
        leftBtns.add(add);
        leftBtns.add(edit);
        leftBtns.add(cancelSub);
        leftBtns.add(del);
        leftBtns.add(refresh);
        actionRow.add(leftBtns, BorderLayout.WEST);
        actionRow.add(UiTheme.hintLabel("双击行可编辑"), BorderLayout.EAST);

        JPanel filterRow = new JPanel(new BorderLayout(8, 0));
        filterRow.setBackground(UiTheme.CARD);
        JPanel filterLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        filterLeft.setBackground(UiTheme.CARD);
        searchField.setFont(UiTheme.BASE);
        searchField.setPreferredSize(new Dimension(130, 28));
        searchField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiTheme.BORDER, 1),
            BorderFactory.createEmptyBorder(2, 6, 2, 6)
        ));
        categoryFilter.setFont(UiTheme.BASE);
        statusFilter.setFont(UiTheme.BASE);
        JButton resetFilter = UiTheme.secondaryButton("重置");
        filterLeft.add(new JLabel("搜索："));
        filterLeft.add(searchField);
        filterLeft.add(new JLabel("分类："));
        filterLeft.add(categoryFilter);
        filterLeft.add(new JLabel("状态："));
        filterLeft.add(statusFilter);
        filterLeft.add(resetFilter);
        filterRow.add(filterLeft, BorderLayout.WEST);
        filterRow.add(countHint, BorderLayout.EAST);

        rowWrap.add(actionRow);
        rowWrap.add(filterRow);
        topCard.add(rowWrap, BorderLayout.CENTER);
        add(topCard, BorderLayout.NORTH);

        // 中部订阅列表卡片
        JPanel tableCard = UiTheme.cardPanel();
        tableCard.add(UiTheme.sectionTitle("订阅列表"), BorderLayout.NORTH);
        UiTheme.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(46);
        table.getColumnModel().getColumn(1).setPreferredWidth(140);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        add.addActionListener(e -> openForm(null));
        edit.addActionListener(e -> editSelected());
        cancelSub.addActionListener(e -> cancelSelected());
        del.addActionListener(e -> doDelete());
        refresh.addActionListener(e -> load());
        resetFilter.addActionListener(e -> {
            loadingFilter = true;
            try {
                searchField.setText("");
                if (categoryFilter.getItemCount() > 0) categoryFilter.setSelectedIndex(0);
                statusFilter.setSelectedIndex(0);
            } finally {
                loadingFilter = false;
            }
            applyFilter();
        });
        categoryFilter.addActionListener(e -> {
            if (!loadingFilter) applyFilter();
        });
        statusFilter.addActionListener(e -> {
            if (!loadingFilter) applyFilter();
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { if (!loadingFilter) applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e) { if (!loadingFilter) applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { if (!loadingFilter) applyFilter(); }
        });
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

    private void reloadCategoryFilter() {
        Category prev = (Category) categoryFilter.getSelectedItem();
        int prevId = prev == null ? -1 : prev.getId();
        loadingFilter = true;
        try {
            categoryFilter.removeAllItems();
            categoryFilter.addItem(new Category(-1, "全部分类"));
            int selectedIndex = 0;
            List<Category> cats = categoryService.list();
            for (int i = 0; i < cats.size(); i++) {
                Category c = cats.get(i);
                categoryFilter.addItem(c);
                if (c.getId() == prevId) selectedIndex = i + 1;
            }
            categoryFilter.setSelectedIndex(selectedIndex);
        } finally {
            loadingFilter = false;
        }
    }

    private void load() {
        reloadCategoryFilter();
        allSubs = service.list();
        applyFilter();
    }

    // 根据关键词、分类、状态在内存中筛选展示
    private void applyFilter() {
        String keyword = searchField.getText().trim().toLowerCase();
        Category catSel = (Category) categoryFilter.getSelectedItem();
        int catId = catSel == null ? -1 : catSel.getId();
        String statusSel = (String) statusFilter.getSelectedItem();

        current = new ArrayList<>();
        model.setRowCount(0);
        for (Subscription s : allSubs) {
            String catName = s.getCategoryName() == null ? "未分类" : s.getCategoryName();
            String status = statusText(s);
            if (!keyword.isEmpty()
                    && !s.getName().toLowerCase().contains(keyword)
                    && !catName.toLowerCase().contains(keyword)) {
                continue;
            }
            if (catId != -1 && s.getCategoryId() != catId) {
                continue;
            }
            if (statusSel != null && !"全部状态".equals(statusSel) && !statusSel.equals(status)) {
                continue;
            }
            current.add(s);
            model.addRow(new Object[]{
                s.getId(),
                s.getName(),
                catName,
                String.format("¥ %.2f", s.getPrice()),
                String.format("¥ %.2f", s.monthlyCost()),
                s.getCycle().label,
                s.getStartDate(),
                s.getNextRenewal() == null ? "-" : s.getNextRenewal(),
                s.getEndDate() == null ? "长期" : s.getEndDate(),
                status
            });
        }
        countHint.setText("显示 " + current.size() + " / " + allSubs.size() + " 项");
    }

    // 一键取消订阅：把结束日设为今天，避免手动编辑输入日期
    private void cancelSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先选择要取消的订阅");
            return;
        }
        Subscription target = current.get(row);
        if (!target.isActive()) {
            JOptionPane.showMessageDialog(this, "该订阅当前未启用");
            return;
        }
        LocalDate today = LocalDate.now();
        if (target.getStartDate().isAfter(today)) {
            JOptionPane.showMessageDialog(this,
                "该订阅尚未开始（起始日晚于今天），如需取消请编辑结束日或直接删除");
            return;
        }
        if (target.getEndDate() != null && !target.getEndDate().isAfter(today)) {
            JOptionPane.showMessageDialog(this,
                "该订阅已设置结束日为 " + target.getEndDate() + "（如需恢复长期，请双击编辑并清空结束日）");
            return;
        }
        int ok = JOptionPane.showConfirmDialog(this,
            "确认将「" + target.getName() + "」的结束日设为今天（" + today + "）？\n设置后明天起视为已结束，后续不再计入待支出与续费提醒。",
            "取消订阅确认", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;

        try {
            Subscription updated = new Subscription();
            updated.setId(target.getId());
            updated.setName(target.getName());
            updated.setCategoryId(target.getCategoryId());
            updated.setCategoryName(target.getCategoryName());
            updated.setPrice(target.getPrice());
            updated.setCycle(target.getCycle());
            updated.setStartDate(target.getStartDate());
            updated.setEndDate(today);
            updated.setActive(target.isActive());
            service.update(updated);
            load();
            refreshTotal.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "取消失败", JOptionPane.ERROR_MESSAGE);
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

    private void styleField(JTextField field) {
        field.setFont(UiTheme.BASE);
        field.setPreferredSize(new Dimension(220, 34));
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiTheme.BORDER, 1),
            BorderFactory.createEmptyBorder(4, 10, 4, 10)
        ));
    }

    private void addFormRow(JPanel form, GridBagConstraints gc, int row, String labelText, JComponent input) {
        JLabel label = new JLabel(labelText);
        label.setFont(UiTheme.BOLD);
        label.setForeground(UiTheme.TEXT);

        gc.gridx = 0; gc.gridy = row; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;
        form.add(label, gc);
        gc.gridx = 1; gc.gridy = row; gc.weightx = 1; gc.fill = GridBagConstraints.HORIZONTAL;
        form.add(input, gc);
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
        dlg.setSize(480, 440);
        dlg.setMinimumSize(new Dimension(460, 420));
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout());
        dlg.getContentPane().setBackground(UiTheme.BG);

        JPanel formWrap = new JPanel(new BorderLayout());
        formWrap.setBackground(UiTheme.BG);
        formWrap.setBorder(BorderFactory.createEmptyBorder(16, 18, 8, 18));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UiTheme.CARD);
        form.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UiTheme.BORDER, 1),
            BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(6, 4, 6, 4);
        gc.anchor = GridBagConstraints.WEST;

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

        styleField(name);
        styleField(price);
        styleField(start);
        styleField(end);
        cat.setFont(UiTheme.BASE);
        cat.setPreferredSize(new Dimension(220, 34));
        cycle.setFont(UiTheme.BASE);
        cycle.setPreferredSize(new Dimension(220, 34));

        addFormRow(form, gc, 0, "订阅名称：", name);
        addFormRow(form, gc, 1, "所属分类：", cat);
        addFormRow(form, gc, 2, "周期价格(元)：", price);
        addFormRow(form, gc, 3, "付费周期：", cycle);
        addFormRow(form, gc, 4, "起始日(yyyy-MM-dd)：", start);
        addFormRow(form, gc, 5, "结束日(留空=长期)：", end);

        formWrap.add(form, BorderLayout.CENTER);
        dlg.add(formWrap, BorderLayout.CENTER);

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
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
