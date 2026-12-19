package lifeos.service;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import lifeos.dao.MonthlySpendDao;
import lifeos.model.MonthlySpend;

// 模块负责人：陈创川（月度支出模块 / 录入与校验）
public class SpendService {
    private final MonthlySpendDao dao = new MonthlySpendDao();

    public void save(String ym, double amount, String note) {
        if (ym == null || ym.trim().isEmpty())
            throw new IllegalArgumentException("月份格式应为 yyyy-MM");
        String normalizedYm = ym.trim();
        try {
            YearMonth.parse(normalizedYm);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("月份格式应为 yyyy-MM");
        }
        if (!Double.isFinite(amount) || amount < 0)
            throw new IllegalArgumentException("金额必须是有限的非负数");
        dao.upsert(normalizedYm, amount, note == null ? "" : note);
    }

    public List<MonthlySpend> list() {
        return dao.list();
    }

    public void delete(String ym) {
        dao.delete(ym);
    }

    // 当前月实际支出；未填写返回 null。
    public Double currentActual() {
        String now = YearMonth.now().toString();
        for (MonthlySpend m : dao.list()) {
            if (m.getYm().equals(now)) return m.getAmount();
        }
        return null;
    }
}
