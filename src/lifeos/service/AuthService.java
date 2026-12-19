package lifeos.service;

import lifeos.dao.UserDao;
import lifeos.model.User;

// 模块负责人：卢玉松（登录模块 / 账号密码校验）
public class AuthService {
    private final UserDao userDao = new UserDao();

    // 校验通过返回用户，否则抛 IllegalArgumentException 由界面提示。
    public User login(String username, String password) {
        if (username == null || username.trim().isEmpty())
            throw new IllegalArgumentException("账号不能为空");
        if (password == null || password.isEmpty())
            throw new IllegalArgumentException("密码不能为空");
        User u = userDao.findByUsername(username.trim());
        if (u == null || !u.getPassword().equals(password))
            throw new IllegalArgumentException("账号或密码错误");
        return u;
    }
}