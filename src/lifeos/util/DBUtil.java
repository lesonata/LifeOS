package lifeos.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

// 模块负责人：卢玉松（数据设计 / 数据库连接与配置读取）
// 账号密码从本地 db.properties 读取（该文件被 .gitignore 忽略，不上传 GitHub）。
// 仓库中只提供 db.properties.example 占位示例；克隆后复制并填本机密码即可运行。
public class DBUtil {
    private static final String DEFAULT_URL =
        "jdbc:mysql://localhost/lifeos?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai";

    private static final String URL;
    private static final String USER;
    private static final String PWD;

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("缺少 MySQL 驱动 jar", e);
        }
        Properties p = new Properties();
        File f = new File("db.properties");
        if (f.exists()) {
            try (InputStream in = new FileInputStream(f)) {
                p.load(in);
            } catch (Exception e) {
                throw new RuntimeException("读取 db.properties 失败", e);
            }
        }
        URL = p.getProperty("url", DEFAULT_URL);
        USER = p.getProperty("user", "root");
        PWD = p.getProperty("password", "");
    }

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(URL, USER, PWD);
    }
}