package lifeos.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import lifeos.model.Cycle;
import lifeos.model.Subscription;
import lifeos.util.DBUtil;

// 模块负责人：卢玉松（数据设计 / 订阅 CRUD / 事务级联删除）
public class SubscriptionDao {

    private Subscription map(ResultSet rs) throws Exception {
        Subscription s = new Subscription();
        s.setId(rs.getInt("id"));
        s.setName(rs.getString("name"));
        s.setCategoryId(rs.getInt("category_id"));
        s.setCategoryName(rs.getString("cname"));
        s.setPrice(rs.getDouble("price"));
        s.setCycle(Cycle.fromName(rs.getString("cycle")));
        s.setStartDate(rs.getDate("start_date").toLocalDate());
        s.setNextRenewal(rs.getDate("next_renewal").toLocalDate());
        s.setEndDate(rs.getDate("end_date") == null ? null : rs.getDate("end_date").toLocalDate());
        s.setActive(rs.getInt("active") == 1);
        return s;
    }

    public List<Subscription> list() {
        List<Subscription> out = new ArrayList<>();
        String sql = "SELECT s.*, c.name AS cname FROM subscription s "
                   + "LEFT JOIN category c ON s.category_id = c.id ORDER BY s.id";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(map(rs));
            return out;
        } catch (Exception e) {
            throw new RuntimeException("查询订阅失败: " + e.getMessage(), e);
        }
    }

    public void insert(Subscription s) {
        String sql = "INSERT INTO subscription(name,category_id,price,cycle,start_date,next_renewal,end_date,active) "
                   + "VALUES (?,?,?,?,?,?,?,?)";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.getName());
            ps.setInt(2, s.getCategoryId());
            ps.setDouble(3, s.getPrice());
            ps.setString(4, s.getCycle().name());
            ps.setDate(5, Date.valueOf(s.getStartDate()));
            ps.setDate(6, Date.valueOf(s.getNextRenewal()));
            ps.setDate(7, s.getEndDate() == null ? null : Date.valueOf(s.getEndDate()));
            ps.setInt(8, s.isActive() ? 1 : 0);
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("新增订阅失败: " + e.getMessage(), e);
        }
    }

    public void update(Subscription s) {
        String sql = "UPDATE subscription SET name=?,category_id=?,price=?,cycle=?,start_date=?,next_renewal=?,end_date=?,active=? "
                   + "WHERE id=?";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.getName());
            ps.setInt(2, s.getCategoryId());
            ps.setDouble(3, s.getPrice());
            ps.setString(4, s.getCycle().name());
            ps.setDate(5, Date.valueOf(s.getStartDate()));
            ps.setDate(6, Date.valueOf(s.getNextRenewal()));
            ps.setDate(7, s.getEndDate() == null ? null : Date.valueOf(s.getEndDate()));
            ps.setInt(8, s.isActive() ? 1 : 0);
            ps.setInt(9, s.getId());
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("修改订阅失败: " + e.getMessage(), e);
        }
    }

    public void delete(int id) {
        try (Connection c = DBUtil.get()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM usage_record WHERE subscription_id=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM subscription WHERE id=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (Exception e) {
                c.rollback();
                throw e;
            }
        } catch (Exception e) {
            throw new RuntimeException("删除订阅失败: " + e.getMessage(), e);
        }
    }
}