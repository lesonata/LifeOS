package lifeos.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lifeos.dao.MonthlySpendDao;
import lifeos.dao.SubscriptionDao;
import lifeos.model.MonthlySpend;
import lifeos.model.Subscription;
import lifeos.util.DateUtil;

// 模块负责人：成员B（费用统计 / 多维聚合）
// 分类口径=生效订阅月均成本；月度口径优先用实际支出，无实际数据时回退计划推算。
public class StatsService {
    private final SubscriptionDao subDao = new SubscriptionDao();
    private final MonthlySpendDao spendDao = new MonthlySpendDao();

    // 分类统计：{分类名, 月均成本合计}
    public List<Object[]> byCategory() {
        Map<String, Double> map = new LinkedHashMap<>();
        for (Subscription s : subDao.list()) {
            if (!s.isActive() || s.isEnded()) continue;
            String key = s.getCategoryName() == null ? "未分类" : s.getCategoryName();
            map.merge(key, s.monthlyCost(), Double::sum);
        }
        List<Object[]> out = new ArrayList<>();
        map.forEach((k, v) -> out.add(new Object[]{k, v}));
        return out;
    }

    // 月度统计：{yyyy-MM, 金额}，优先实际支出，否则回退近12个月计划推算。
    public List<Object[]> byMonth() {
        List<MonthlySpend> actual = spendDao.list();
        Map<String, Double> map = new TreeMap<>();
        if (!actual.isEmpty()) {
            for (MonthlySpend m : actual) map.put(m.getYm(), m.getAmount());
        } else {
            LocalDate to = LocalDate.now();
            LocalDate from = to.minusMonths(11).withDayOfMonth(1);
            for (Subscription s : subDao.list()) {
                if (!s.isActive()) continue;
                for (LocalDate d : DateUtil.renewals(s.getStartDate(), s.getCycle(), from, s.capTo(to))) {
                    map.merge(YearMonth.from(d).toString(), s.getPrice(), Double::sum);
                }
            }
        }
        List<Object[]> out = new ArrayList<>();
        map.forEach((k, v) -> out.add(new Object[]{k, v}));
        return out;
    }

    // 年度统计：该年各月之和。
    public double byYear(int year) {
        double sum = 0;
        for (Object[] row : byMonth()) {
            if (((String) row[0]).startsWith(year + "-")) sum += (double) row[1];
        }
        return sum;
    }

    // 某月"应支出"（计划口径）：该月内所有生效订阅续费金额之和，结束日后的不再计入。
    public double planForMonth(YearMonth ym) {
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();
        double sum = 0;
        for (Subscription s : subDao.list()) {
            if (!s.isActive() || s.isEnded()) continue;
            if (s.getEndDate() != null && s.getEndDate().isBefore(from)) continue;
            sum += DateUtil.renewals(s.getStartDate(), s.getCycle(), from, s.capTo(to)).size() * s.getPrice();
        }
        return sum;
    }
}