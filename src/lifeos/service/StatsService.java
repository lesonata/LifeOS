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

// 模块负责人：陈创川（费用统计 / 多维聚合 / 本月已支出与待支出拆分）
// 分类口径=生效订阅月均成本；月度口径=近12个月自动推算为主，有手动登记的月份用手动金额覆盖。
public class StatsService {
    private final SubscriptionDao subDao = new SubscriptionDao();
    private final MonthlySpendDao spendDao = new MonthlySpendDao();

    // 分类统计：{分类名, 月均成本合计}（仅统计今天正在生效的订阅）
    public List<Object[]> byCategory() {
        Map<String, Double> map = new LinkedHashMap<>();
        LocalDate today = LocalDate.now();
        for (Subscription s : subDao.list()) {
            if (!s.isEffectiveOn(today)) continue;
            String key = s.getCategoryName() == null ? "未分类" : s.getCategoryName();
            map.merge(key, s.monthlyCost(), Double::sum);
        }
        List<Object[]> out = new ArrayList<>();
        map.forEach((k, v) -> out.add(new Object[]{k, v}));
        return out;
    }

    // 近 12 个月月度统计：{yyyy-MM, 金额, 来源}
    // 先按订阅生成完整 12 个月（本月仅统计到今天，不含未到期扣费），再把手动登记过的月份覆盖上去。
    public List<Object[]> byMonthDetailed() {
        LocalDate today = LocalDate.now();
        YearMonth first = YearMonth.from(today).minusMonths(11);
        YearMonth last = YearMonth.from(today);

        Map<String, Double> amountMap = new TreeMap<>();
        Map<String, String> sourceMap = new TreeMap<>();
        for (YearMonth m = first; !m.isAfter(last); m = m.plusMonths(1)) {
            amountMap.put(m.toString(), 0.0);
            sourceMap.put(m.toString(), "自动推算");
        }

        // 先按订阅推算近 12 个月（截止今天，未到期的不计入本月已支出）
        for (Subscription s : subDao.list()) {
            if (!s.isActive()) continue;
            LocalDate end = s.capTo(today);
            for (LocalDate d : DateUtil.renewals(s.getStartDate(), s.getCycle(), first.atDay(1), end)) {
                String key = YearMonth.from(d).toString();
                if (amountMap.containsKey(key)) {
                    amountMap.merge(key, s.getPrice(), Double::sum);
                }
            }
        }

        // 手动登记过的月份覆盖对应月份，避免因为只填了某一个月而丢掉其他月份
        for (MonthlySpend m : spendDao.list()) {
            amountMap.put(m.getYm(), m.getAmount());
            sourceMap.put(m.getYm(), "手动登记");
        }

        List<Object[]> out = new ArrayList<>();
        for (String key : amountMap.keySet()) {
            out.add(new Object[]{key, amountMap.get(key), sourceMap.get(key)});
        }
        return out;
    }

    // 兼容旧接口：{yyyy-MM, 金额}
    public List<Object[]> byMonth() {
        List<Object[]> out = new ArrayList<>();
        for (Object[] row : byMonthDetailed()) {
            out.add(new Object[]{row[0], row[1]});
        }
        return out;
    }

    // 年度统计：该年有手动登记记录时优先汇总手动记录，否则回退为订阅推算（截至今天）。
    public double byYear(int year) {
        if (year < 1 || year > 9999) throw new IllegalArgumentException("年份应在 1 到 9999 之间");
        double sum = 0;
        boolean hasActualForYear = false;
        for (MonthlySpend m : spendDao.list()) {
            if (YearMonth.parse(m.getYm()).getYear() == year) {
                sum += m.getAmount();
                hasActualForYear = true;
            }
        }
        if (hasActualForYear) return sum;
        LocalDate from = LocalDate.of(year, 1, 1);
        LocalDate to = LocalDate.of(year, 12, 31);
        if (to.isAfter(LocalDate.now())) to = LocalDate.now();
        for (Subscription s : subDao.list()) {
            if (!s.isActive()) continue;
            sum += DateUtil.renewals(s.getStartDate(), s.getCycle(), from, s.capTo(to)).size() * s.getPrice();
        }
        return sum;
    }

    // 某月“已支出”（仅统计截至今天的已到期扣费；未来月份返回 0，过去月份统计整月）。
    public double spentSoFarForMonth(YearMonth ym) {
        LocalDate from = ym.atDay(1);
        LocalDate today = LocalDate.now();
        LocalDate monthEnd = ym.atEndOfMonth();
        if (from.isAfter(today)) return 0;
        LocalDate to = monthEnd.isAfter(today) ? today : monthEnd;
        return sumRenewals(from, to);
    }

    // 某月“待支出”（仅统计今天之后到月末尚未扣费的续费；过去月份返回 0）。
    public double upcomingForMonth(YearMonth ym) {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = ym.atDay(1);
        LocalDate monthEnd = ym.atEndOfMonth();
        if (!monthEnd.isAfter(today)) return 0;
        LocalDate from = today.isBefore(monthStart) ? monthStart : today.plusDays(1);
        return sumRenewals(from, monthEnd);
    }

    // 某月“应支出/预计总支出”：整月内所有启用订阅的续费金额之和（结束日后不计入）。
    public double planForMonth(YearMonth ym) {
        return sumRenewals(ym.atDay(1), ym.atEndOfMonth());
    }

    private double sumRenewals(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) return 0;
        double sum = 0;
        for (Subscription s : subDao.list()) {
            if (!s.isActive()) continue;
            if (s.getEndDate() != null && s.getEndDate().isBefore(from)) continue;
            sum += DateUtil.renewals(s.getStartDate(), s.getCycle(), from, s.capTo(to)).size() * s.getPrice();
        }
        return sum;
    }

    public List<Object[]> monthlyDerived(int monthsBack) {
        LocalDate today = LocalDate.now();
        YearMonth first = YearMonth.from(today).minusMonths(monthsBack - 1);
        return deriveMonthly(subDao.list(), first, today);
    }

    public List<Object[]> completedMonthlyDerived(int monthsBack) {
        List<Subscription> subscriptions = subDao.list();
        YearMonth last = YearMonth.now().minusMonths(1);
        YearMonth earliest = null;
        for (Subscription s : subscriptions) {
            YearMonth start = YearMonth.from(s.getStartDate());
            if (!start.isAfter(last) && (earliest == null || start.isBefore(earliest))) earliest = start;
        }
        if (earliest == null) return new ArrayList<>();
        YearMonth first = last.minusMonths(monthsBack - 1);
        if (earliest.isAfter(first)) first = earliest;
        return deriveMonthly(subscriptions, first, last.atEndOfMonth());
    }

    private List<Object[]> deriveMonthly(List<Subscription> subscriptions, YearMonth first, LocalDate to) {
        Map<String, Double> map = new TreeMap<>();
        YearMonth last = YearMonth.from(to);
        for (YearMonth month = first; !month.isAfter(last); month = month.plusMonths(1)) {
            map.put(month.toString(), 0.0);
        }
        for (Subscription s : subscriptions) {
            for (LocalDate d : DateUtil.renewals(s.getStartDate(), s.getCycle(), first.atDay(1), s.capTo(to))) {
                String key = YearMonth.from(d).toString();
                if (map.containsKey(key)) map.merge(key, s.getPrice(), Double::sum);
            }
        }
        List<Object[]> out = new ArrayList<>();
        map.forEach((k, v) -> out.add(new Object[]{k, v}));
        return out;
    }

    // 近 monthsBack 个月按分类的支出（同样尊重结束日，截至今天）。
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
