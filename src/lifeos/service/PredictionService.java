package lifeos.service;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import lifeos.model.MonthlySpend;
import lifeos.util.Regression;

// 模块负责人：张佳乐（组长 / 预测模块 / A、B 双口径对比）
// 历史序列由订阅自动推算（含已取消订阅结束日前的费用），随结束日变化。
// A=未来已启用订阅的计划支出（按结束日截断）；B=对历史推算序列回归外推。
public class PredictionService {
    private final StatsService statsService = new StatsService();

    // 只用已结束的月份，避免把本月尚未扣费误判为支出下降。
    public List<MonthlySpend> history() {
        List<MonthlySpend> out = new ArrayList<>();
        for (Object[] r : statsService.completedMonthlyDerived(12)) {
            out.add(new MonthlySpend((String) r[0], (double) r[1], ""));
        }
        return out;
    }

    // A 口径：未来 months 个月计划支出合计（按结束日截断，已结束的不计入）。
    public double planTotal(int months) {
        double sum = 0;
        for (int i = 1; i <= months; i++) sum += statsService.planForMonth(YearMonth.now().plusMonths(i));
        return sum;
    }

    // B 口径：回归外推未来 months 个月合计；历史不足 3 个月返回 null。
    public Double regressionTotal(int months) {
        double[] y = derivedSeries();
        if (y.length < 3) return null;
        double[] coef = Regression.fit(y);
        if (coef == null) return null;
        double sum = 0;
        // 历史截止上月；本月是下一个下标，预测从下个月开始。
        for (int m = y.length + 2; m <= y.length + months + 1; m++) {
            sum += Math.max(0, Regression.predict(coef, m));
        }
        return sum;
    }

    private double[] derivedSeries() {
        List<Object[]> list = statsService.completedMonthlyDerived(12);
        double[] y = new double[list.size()];
        for (int i = 0; i < list.size(); i++) y[i] = (double) list.get(i)[1];
        return y;
    }

    // 未来逐月序列（供叠加图）：有回归用回归，否则用计划。
    public List<Double> futureMonthly(int months) {
        double[] y = derivedSeries();
        double[] coef = y.length >= 3 ? Regression.fit(y) : null;
        List<Double> out = new ArrayList<>();
        for (int i = 1; i <= months; i++) {
            if (coef != null) out.add(Math.max(0, Regression.predict(coef, y.length + i + 1)));
            else out.add(statsService.planForMonth(YearMonth.now().plusMonths(i)));
        }
        return out;
    }

    public String interpret(Double b, double a) {
        if (b == null) return "完整历史月份不足 3 个月，B 暂不预测；图中未来金额采用计划估算。";
        double diff = b - a;
        if (Math.abs(diff) < Math.max(1, a * 0.1)) return "B≈A：历史趋势与已登记计划接近，仅供参考。";
        if (diff > 0) return "B>A：历史趋势高于已登记计划，可能与订阅变化或扣费周期有关。";
        return "B<A：已登记计划高于历史趋势，可能与订阅变化或扣费周期有关。";
    }
}