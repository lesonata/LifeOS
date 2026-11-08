package lifeos.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lifeos.dao.SubscriptionDao;
import lifeos.dao.UsageRecordDao;
import lifeos.model.Subscription;
import lifeos.util.DateUtil;

// 模块负责人：组长（价值分析 / 单次成本 / 取消节省 / 性价比排行）
public class ValueService {
    private final SubscriptionDao subDao = new SubscriptionDao();
    private final UsageRecordDao usageDao = new UsageRecordDao();

    public static class ValueRow {
        public Subscription sub;
        public int count;
        public double totalSpent;
        public Double singleCost;   // null = 未使用
        public double monthlySaving;
        public double yearlySaving;
    }

    public ValueRow analyze(Subscription s) {
        ValueRow r = new ValueRow();
        r.sub = s;
        r.count = usageDao.countBySub(s.getId());
        // 累计支出只算到结束日（若已取消），否则算到今天。
        LocalDate to = s.capTo(LocalDate.now());
        int charges = DateUtil.renewals(s.getStartDate(), s.getCycle(), s.getStartDate(), to).size();
        r.totalSpent = charges * s.getPrice();
        r.singleCost = r.count > 0 ? r.totalSpent / r.count : null;
        // 已结束的订阅不再产生未来费用，可省为0。
        r.monthlySaving = s.isEnded() ? 0 : s.monthlyCost();
        r.yearlySaving = s.isEnded() ? 0 : s.monthlyCost() * 12;
        return r;
    }

    // 性价比排行：未使用排最前，其余按单次成本从高到低；已取消的不参与排行。
    public List<ValueRow> ranking() {
        List<ValueRow> rows = new ArrayList<>();
        for (Subscription s : subDao.list()) {
            if (s.isActive() && !s.isEnded()) rows.add(analyze(s));
        }
        rows.sort(Comparator
            .comparing((ValueRow r) -> r.singleCost == null ? 0 : 1)   // 未使用(0)在前
            .thenComparing(r -> r.singleCost == null ? 0 : -r.singleCost));
        return rows;
    }
}