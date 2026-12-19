package lifeos.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import lifeos.model.Category;
import lifeos.service.CategoryService;

// 模块负责人：卢玉松（分类管理模块 / 界面）
// 支持新增、双击重命名、删除（有订阅引用的分类禁止删除）。
public class CategoryPanel extends JPanel {
    private final CategoryService service = new CategoryService();
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "分类名称"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public CategoryPanel() {
        setLayout(new BorderLayout(12, 12));
        setBackground(UiTheme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        JPanel topCard = UiTheme.cardPanel();
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        btns.setBackground(UiTheme.CARD);
        JButton add = UiTheme.primaryButton("+ 新增分类");
        JButton edit = UiTheme.secondaryButton("重命名");
        JButton del = UiTheme.dangerButton("删除");
        JButton refresh = UiTheme.secondaryButton("刷新");
        btns.add(add);
        btns.add(edit);
        btns.add(del);
        btns.add(refresh);
        topCard.add(btns, BorderLayout.WEST);
        topCard.add(UiTheme.hintLabel("提示：双击分类行可直接改名；已有订阅的分类禁止删除"), BorderLayout.EAST);
        add(topCard, BorderLayout.NORTH);

        JPanel tableCard = UiTheme.cardPanel();
        tableCard.add(UiTheme.sectionTitle("订阅分类列表"), BorderLayout.NORTH);
        UiTheme.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(80);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        add.addActionListener(e -> doAdd());
        edit.addActionListener(e -> doEdit());
        del.addActionListener(e -> doDelete());
        refresh.addActionListener(e -> load());
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) doEdit();
            }
        });
        load();
    }

    public void refresh() { load(); }

    private void load() {
        model.setRowCount(0);
        List<Category> list = service.list();
        for (Category c : list) model.addRow(new Object[]{c.getId(), c.getName()});
    }

    private void doAdd() {
        String name = JOptionPane.showInputDialog(this, "请输入新分类名称：", "新增分类", JOptionPane.PLAIN_MESSAGE);
        if (name == null) return;
        try {
            service.add(name);
            load();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "新增失败", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doEdit() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先选择要修改的分类");
            return;
        }
        int id = (int) model.getValueAt(row, 0);
        String oldName = (String) model.getValueAt(row, 1);
        String name = (String) JOptionPane.showInputDialog(this, "请输入新的分类名称：", "重命名分类",
            JOptionPane.PLAIN_MESSAGE, null, null, oldName);
        if (name == null) return;
        try {
            service.update(id, name);
            load();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "修改失败", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doDelete() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "请先选择要删除的分类");
            return;
        }
        int id = (int) model.getValueAt(row, 0);
        String name = (String) model.getValueAt(row, 1);
        if (JOptionPane.showConfirmDialog(this, "确认删除分类「" + name + "」？",
                "确认删除", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            service.delete(id);
            load();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "删除失败", JOptionPane.ERROR_MESSAGE);
        }
    }
}
