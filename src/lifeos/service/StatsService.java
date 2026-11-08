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

    // 由订阅自动推算的近 monthsBack 个月支出（含已取消订阅在结束日前的费用）。
    // 结束日之前的月份计费，结束日之后的月份不计；已取消订阅不消失。
    public List<Object[]> monthlyDerived(int monthsBack) {
        YearMonth now = YearMonth.now();
        Map<String, Double> map = new TreeMap<>();
        for (int i = monthsBack - 1; i >= 0; i--) map.put(now.minusMonths(i).toString(), 0.0);
        LocalDate windowStart = now.minusMonths(monthsBack - 1).atDay(1);
        for (Subscription s : subDao.list()) {
            LocalDate to = s.capTo(LocalDate.now());
            for (LocalDate d : DateUtil.renewals(s.getStartDate(), s.getCycle(), windowStart, to)) {
                String key = YearMonth.from(d).toString();
                if (map.containsKey(key)) map.merge(key, s.getPrice(), Double::sum);
            }
        }
        List<Object[]> out = new ArrayList<>();
        map.forEach((k, v) -> out.add(new Object[]{k, v}));
        return out;
    }

    // 近 monthsBack 个月按分类的支出（同样尊重结束日）。
    public List<Object[]> categoryDerived(int monthsBack) {
        Map<String, Double> map = new LinkedHashMap<>();
        LocalDate windowStart = YearMonth.now().minusMonths(monthsBack - 1).atDay(1);
        for (Subscription s : subDao.list()) {
            LocalDate to = s.capTo(LocalDate.now());
            double sum = DateUtil.renewals(s.getStartDate(), s.getCycle(), windowStart, to).size() * s.getPrice();
            if (sum <= 0) continue;
            String key = s.getCategoryName() == null ? "未分类" : s.getCategoryName();
            map.merge(key, sum, Double::sum);
        }
        List<Object[]> out = new ArrayList<>();
        map.forEach((k, v) -> out.add(new Object[]{k, v}));
        return out;
    }

    // 把月度序列按 bucket(1/3/6) 个月聚合。
    public List<Object[]> aggregate(List<Object[]> monthly, int bucket) {
        List<Object[]> out = new ArrayList<>();
        for (int i = 0; i < monthly.size(); i += bucket) {
            double sum = 0;
            String first = (String) monthly.get(i)[0];
            String last = first;
            for (int j = i; j < Math.min(i + bucket, monthly.size()); j++) {
                sum += (double) monthly.get(j)[1];
                last = (String) monthly.get(j)[0];
            }
            out.add(new Object[]{bucket == 1 ? first : first + "~" + last, sum});
        }
        return out;
    }
}