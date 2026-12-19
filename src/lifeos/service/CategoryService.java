package lifeos.service;

import java.util.List;
import lifeos.dao.CategoryDao;
import lifeos.model.Category;

// 模块负责人：卢玉松（分类管理模块 / 业务与引用校验）
public class CategoryService {
    private final CategoryDao dao = new CategoryDao();

    public List<Category> list() {
        return dao.list();
    }

    public void add(String name) {
        if (name == null || name.trim().isEmpty())
            throw new IllegalArgumentException("分类名称不能为空");
        dao.insert(name.trim());
    }

    public void update(int id, String name) {
        if (name == null || name.trim().isEmpty())
            throw new IllegalArgumentException("分类名称不能为空");
        dao.update(id, name.trim());
    }

    public void delete(int id) {
        if (dao.countSubscriptions(id) > 0)
            throw new IllegalArgumentException("该分类下仍有订阅，禁止删除");
        dao.delete(id);
    }
}