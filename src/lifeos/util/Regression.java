package lifeos.util;

// 模块负责人：张佳乐（组长 / 预测模块 / 一元线性回归算法）
// 对历史已完成月份的支出序列 y（x=1..n）拟合 y = a + b*x，用于 B 口径趋势预测。
public class Regression {

    // 返回 {a, b}；样本不足 2 个返回 null。
    public static double[] fit(double[] y) {
        int n = y.length;
        if (n < 2) return null;
        double xs = 0, ys = 0, xys = 0, x2s = 0;
        for (int i = 0; i < n; i++) {
            double x = i + 1;
            xs += x; ys += y[i]; xys += x * y[i]; x2s += x * x;
        }
        double denom = n * x2s - xs * xs;
        if (denom == 0) return null;
        double b = (n * xys - xs * ys) / denom;
        double a = (ys - b * xs) / n;
        return new double[]{a, b};
    }

    // 预测第 m 期；系数为 null 时返回 NaN。
    public static double predict(double[] coef, int m) {
        if (coef == null) return Double.NaN;
        return coef[0] + coef[1] * m;
    }
}