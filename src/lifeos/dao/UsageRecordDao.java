package lifeos.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lifeos.model.UsageRecord;
import lifeos.util.DBUtil;

// 模块负责人：成员A（dao / 使用记录 / 防注入）
public class UsageRecordDao {

    public void insert(int subscriptionId, LocalDate useDate, int duration) {
        String sql = "INSERT INTO usage_record(subscription_id, use_date, duration) VALUES (?,?,?)";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, subscriptionId);
            ps.setDate(2, Date.valueOf(useDate));
            ps.setInt(3, duration);
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("记录使用失败: " + e.getMessage(), e);
        }
    }

    public void update(int id, LocalDate useDate, int duration) {
        String sql = "UPDATE usage_record SET use_date=?, duration=? WHERE id=?";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(useDate));
            ps.setInt(2, duration);
            ps.setInt(3, id);
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("修改使用记录失败: " + e.getMessage(), e);
        }
    }

    public void delete(int id) {
        String sql = "DELETE FROM usage_record WHERE id=?";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("删除使用记录失败: " + e.getMessage(), e);
        }
    }

    public int countBySub(int subscriptionId) {
        String sql = "SELECT COUNT(*) FROM usage_record WHERE subscription_id = ?";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, subscriptionId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (Exception e) {
            throw new RuntimeException("统计次数失败: " + e.getMessage(), e);
        }
    }

    public List<UsageRecord> listBySub(int subscriptionId) {
        List<UsageRecord> out = new ArrayList<>();
        String sql = "SELECT id, subscription_id, use_date, duration FROM usage_record "
                   + "WHERE subscription_id = ? ORDER BY use_date DESC, id DESC";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, subscriptionId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new UsageRecord(rs.getInt("id"), rs.getInt("subscription_id"),
                        rs.getDate("use_date").toLocalDate(), rs.getInt("duration")));
                }
            }
            return out;
        } catch (Exception e) {
            throw new RuntimeException("查询使用记录失败: " + e.getMessage(), e);
        }
    }
}