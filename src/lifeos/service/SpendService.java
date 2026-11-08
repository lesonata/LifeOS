package lifeos.service;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import lifeos.dao.MonthlySpendDao;
import lifeos.model.MonthlySpend;

// 模块负责人：成员B（月度实际支出录入 / 校验）
public class SpendService {
    private final MonthlySpendDao dao = new MonthlySpendDao();

    public void save(String ym, double amount, String note) {
        try {
            YearMonth.parse(ym);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("月份格式应为 yyyy-MM");
        }
        if (amount < 0) throw new IllegalArgumentException("金额不能为负");
        dao.upsert(ym, amount, note == null ? "" : note);
    }

    public List<MonthlySpend> list() {
        return dao.list();
    }
}