package lifeos.util;

import java.time.LocalDate;
import lifeos.model.Cycle;

// 模块负责人：组长（日期边界 / 续费推算）
// 设计约定：LocalDate.plusMonths 对月末自动钳制（1-31 +1月 = 2-28/29），
// 该行为作为本系统的续费日约定，边界用例由单元测试覆盖。
public class DateUtil {

    // 按周期累加一次（月+1 / 季+3 / 年+12）。
    public static LocalDate plusCycle(LocalDate d, Cycle c) {
        return d.plusMonths(c.months);
    }

    // 从起始日推算 >= today 的最近一次续费日。
    public static LocalDate nextRenewal(LocalDate start, Cycle c, LocalDate today) {
        LocalDate d = start;
        while (d.isBefore(today)) {
            d = plusCycle(d, c);
        }
        return d;
    }
}