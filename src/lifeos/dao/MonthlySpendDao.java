package lifeos.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import lifeos.model.MonthlySpend;
import lifeos.util.DBUtil;

// 模块负责人：成员A（dao / 月度支出 / 防注入）
public class MonthlySpendDao {

    // 同月重复保存则覆盖（upsert）。
    public void upsert(String ym, double amount, String note) {
        String sql = "INSERT INTO monthly_spend(ym, amount, note) VALUES (?,?,?) "
                   + "ON DUPLICATE KEY UPDATE amount = VALUES(amount), note = VALUES(note)";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ym);
            ps.setDouble(2, amount);
            ps.setString(3, note);
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("保存月度支出失败: " + e.getMessage(), e);
        }
    }

    public void delete(String ym) {
        String sql = "DELETE FROM monthly_spend WHERE ym = ?";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ym);
            ps.executeUpdate();
        } catch (Exception e) {
            throw new RuntimeException("删除月度支出失败: " + e.getMessage(), e);
        }
    }

    public List<MonthlySpend> list() {
        List<MonthlySpend> out = new ArrayList<>();
        String sql = "SELECT ym, amount, note FROM monthly_spend ORDER BY ym";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new MonthlySpend(rs.getString("ym"), rs.getDouble("amount"), rs.getString("note")));
            }
            return out;
        } catch (Exception e) {
            throw new RuntimeException("查询月度支出失败: " + e.getMessage(), e);
        }
    }
}