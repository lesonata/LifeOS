package lifeos.service;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import lifeos.model.MonthlySpend;
import lifeos.util.Regression;

// 模块负责人：组长（A/B 双口径预测 / 3-6-12 个月）
// 历史序列由订阅自动推算（含已取消订阅结束日前的费用），随结束日变化。
// A=未来已登记且未取消订阅的计划支出；B=对历史推算序列回归外推。
public class PredictionService {
    private final StatsService statsService = new StatsService();

    // 历史（近12个月）推算序列，供叠加图与回归。
    public List<MonthlySpend> history() {
        List<MonthlySpend> out = new ArrayList<>();
        for (Object[] r : statsService.monthlyDerived(12)) {
            out.add(new MonthlySpend((String) r[0], (double) r[1], ""));
        }
        return out;
    }

    // A 口径：未来 months 个月计划支出合计（不含已取消）。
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
        for (int m = y.length + 1; m <= y.length + months; m++) {
            sum += Math.max(0, Regression.predict(coef, m));
        }
        return sum;
    }

    private double[] derivedSeries() {
        List<Object[]> list = statsService.monthlyDerived(12);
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
            if (coef != null) out.add(Math.max(0, Regression.predict(coef, y.length + i)));
            else out.add(statsService.planForMonth(YearMonth.now().plusMonths(i)));
        }
        return out;
    }

    // 差值解读：B 基于历史(含已取消)，A 基于未来(不含已取消)。
    public String interpret(Double b, double a) {
        if (b == null) return "历史数据不足 3 个月，B 暂不预测，继续记录。";
        double diff = b - a;
        if (Math.abs(diff) < Math.max(1, a * 0.1)) return "B≈A：支出平稳，订阅结构稳定。";
        if (diff > 0) return "B>A：历史支出高于未来，取消订阅已降低未来支出。";
        return "B<A：未来支出高于历史趋势，可能有新增订阅。";
    }
}