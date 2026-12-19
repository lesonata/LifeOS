package lifeos.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import lifeos.model.Category;
import lifeos.util.DBUtil;

// 模块负责人：卢玉松（数据设计 / 分类数据访问 / 删除引用校验）
public class CategoryDao {

    public List<Category> list() {
        List<Category> out = new ArrayList<>();
        String sql = "SELECT id, name FROM category ORDER BY id";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new Category(rs.getInt("id"), rs.getString("name")));
            }
            return out;
        } catch (Exception e) {
            throw new RuntimeException("查询分类失败: " + e.getMessage(), e);
        }
    }

    public void insert(String name) {
        String sql = "INSERT INTO category(name) VALUES (?)";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("新增分类失败(可能重名): " + e.getMessage(), e);
        }
    }

    public void update(int id, String name) {
        String sql = "UPDATE category SET name = ? WHERE id = ?";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("修改分类失败(可能重名): " + e.getMessage(), e);
        }
    }

    // 被订阅引用的分类禁止删除，返回引用数。
    public int countSubscriptions(int categoryId) {
        String sql = "SELECT COUNT(*) FROM subscription WHERE category_id = ?";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (Exception e) {
            throw new RuntimeException("统计引用失败: " + e.getMessage(), e);
        }
    }

    public void delete(int id) {
        String sql = "DELETE FROM category WHERE id = ?";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("删除分类失败: " + e.getMessage(), e);
        }
    }
}