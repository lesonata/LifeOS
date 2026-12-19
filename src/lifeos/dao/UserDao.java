package lifeos.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import lifeos.model.User;
import lifeos.util.DBUtil;

// 模块负责人：卢玉松（数据设计 / 登录模块数据访问）
public class UserDao {

    public User findByUsername(String username) {
        String sql = "SELECT id, username, password FROM user WHERE username = ?";
        try (Connection c = DBUtil.get();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new User(rs.getInt("id"), rs.getString("username"), rs.getString("password"));
                }
                return null;
            }
        } catch (Exception e) {
            throw new RuntimeException("查询用户失败: " + e.getMessage(), e);
        }
    }
}