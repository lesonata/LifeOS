package lifeos.util;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lifeos.model.Cycle;

// 模块负责人：张佳乐（组长 / 系统总体设计 / 日期边界与续费推算）
// 设计约定：LocalDate.plusMonths 对月末自动钳制（1-31 +1月 = 2-28/29），
// 连续调用时会保持钳制后的日期（如 2-28 +1月 = 3-28），作为本系统的续费日简化规则。
public class DateUtil {

    // 按周期累加一次（月+1 / 季+3 / 年+12）。
    public static LocalDate plusCycle(LocalDate d, Cycle c) {
        return d.plusMonths(c.months);
    }

    // 起始日视为首次购买，下次续费从"起始+一个周期"开始推算 >= today 的最近续费日。
    // 因此今天订阅的月付服务，下次续费为下个月，而非今天。
    public static LocalDate nextRenewal(LocalDate start, Cycle c, LocalDate today) {
        LocalDate d = plusCycle(start, c);
        while (d.isBefore(today)) {
            d = plusCycle(d, c);
        }
        return d;
    }

    // 生成 [from, to] 区间内某订阅的全部续费日（供统计、价值分析等模块调用）。
    public static List<LocalDate> renewals(LocalDate start, Cycle c, LocalDate from, LocalDate to) {
        List<LocalDate> out = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(to); d = plusCycle(d, c)) {
            if (!d.isBefore(from)) out.add(d);
        }
        return out;
    }
}