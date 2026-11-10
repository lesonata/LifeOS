package lifeos.view;

import java.awt.BorderLayout;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToolBar;
import javax.swing.table.DefaultTableModel;
import lifeos.model.Category;
import lifeos.service.CategoryService;

// 模块负责人：成员B（分类管理界面）
public class CategoryPanel extends JPanel {
    private final CategoryService service = new CategoryService();
    private final DefaultTableModel model = new DefaultTableModel(new Object[]{"ID", "分类名称"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);

    public CategoryPanel() {
        setLayout(new BorderLayout());
        setBackground(UiTheme.BG);

        JToolBar bar = new JToolBar();
        bar.setFloatable(false);
        bar.setBackground(UiTheme.BG);
        JButton add = UiTheme.actionButton("新增分类");
        JButton edit = UiTheme.actionButton("编辑分类");
        JButton del = UiTheme.actionButton("删除分类");
        JButton refresh = UiTheme.actionButton("刷新");
        bar.add(add); bar.add(edit); bar.add(del); bar.add(refresh);
        add(bar, BorderLayout.NORTH);

        table.setRowHeight(28);
        table.setFont(UiTheme.BASE);
        add(new JScrollPane(table), BorderLayout.CENTER);

        add.addActionListener(e -> doAdd());
        edit.addActionListener(e -> doEdit());
        del.addActionListener(e -> doDelete());
        refresh.addActionListener(e -> load());
        load();
    }

    public void refresh() { load(); }

    private void load() {
        model.setRowCount(0);
        List<Category> list = service.list();
        for (Category c : list) model.addRow(new Object[]{c.getId(), c.getName()});
    }

    private void doAdd() {
        String name = JOptionPane.showInputDialog(this, "分类名称:");
        if (name == null) return;
        try {
            service.add(name);
            load();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doEdit() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "请先选择一行"); return; }
        int id = (int) model.getValueAt(row, 0);
        String oldName = (String) model.getValueAt(row, 1);
        String name = JOptionPane.showInputDialog(this, "分类名称:", oldName);
        if (name == null) return;
        try {
            service.update(id, name);
            load();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doDelete() {
        int row = table.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "请先选择一行"); return; }
        int id = (int) model.getValueAt(row, 0);
        if (JOptionPane.showConfirmDialog(this, "确认删除该分类?", "确认", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
            return;
        try {
            service.delete(id);
            load();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }
}