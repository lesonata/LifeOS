package lifeos.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import lifeos.dao.MonthlySpendDao;
import lifeos.dao.SubscriptionDao;
import lifeos.model.MonthlySpend;
import lifeos.model.Subscription;
import lifeos.util.DateUtil;
import lifeos.util.Regression;

// 模块负责人：组长（A/B 双口径预测 / 3-6-12 个月）
// A=按已登记订阅计划推算（确定性）；B=对历史实际月支出回归外推（统计性）。
public class PredictionService {
    private final SubscriptionDao subDao = new SubscriptionDao();
    private final MonthlySpendDao spendDao = new MonthlySpendDao();
    private final StatsService statsService = new StatsService();

    public List<MonthlySpend> history() {
        return spendDao.list();
    }

    // A 口径：未来 months 个月计划支出合计。
    public double planTotal(int months) {
        double sum = 0;
        for (int i = 1; i <= months; i++) sum += statsService.planForMonth(YearMonth.now().plusMonths(i));
        return sum;
    }

    // B 口径：回归外推未来 months 个月合计；实际样本不足 3 个月返回 null。
    public Double regressionTotal(int months) {
        double[] y = actualSeries();
        if (y.length < 3) return null;
        double[] coef = Regression.fit(y);
        if (coef == null) return null;
        double sum = 0;
        for (int m = y.length + 1; m <= y.length + months; m++) {
            sum += Math.max(0, Regression.predict(coef, m));
        }
        return sum;
    }

    private double[] actualSeries() {
        List<MonthlySpend> list = spendDao.list();
        double[] y = new double[list.size()];
        for (int i = 0; i < list.size(); i++) y[i] = list.get(i).getAmount();
        return y;
    }

    // 未来逐月序列（供叠加图）：有回归用回归，否则用计划。
    public List<Double> futureMonthly(int months) {
        double[] y = actualSeries();
        double[] coef = y.length >= 3 ? Regression.fit(y) : null;
        List<Double> out = new ArrayList<>();
        for (int i = 1; i <= months; i++) {
            if (coef != null) out.add(Math.max(0, Regression.predict(coef, y.length + i)));
            else out.add(statsService.planForMonth(YearMonth.now().plusMonths(i)));
        }
        return out;
    }

    // 差值解读。
    public String interpret(Double b, double a) {
        if (b == null) return "实际数据不足 3 个月，B 暂不预测，继续记录。";
        double diff = b - a;
        if (Math.abs(diff) < Math.max(1, a * 0.1)) return "B≈A：订阅登记完整，计划可信。";
        if (diff > 0) return "B>A：存在计划外支出（新增/未登记），建议补登记。";
        return "B<A：可能有已取消未删除的订阅，建议清理。";
    }
}