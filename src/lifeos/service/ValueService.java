package lifeos.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lifeos.dao.SubscriptionDao;
import lifeos.dao.UsageRecordDao;
import lifeos.model.Subscription;
import lifeos.model.UsageRecord;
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
        LocalDate to = s.capTo(LocalDate.now());
        for (UsageRecord record : usageDao.listBySub(s.getId())) {
            LocalDate date = record.getUseDate();
            if (!date.isBefore(s.getStartDate()) && !date.isAfter(to)) r.count++;
        }
        int charges = DateUtil.renewals(s.getStartDate(), s.getCycle(), s.getStartDate(), to).size();
        r.totalSpent = charges * s.getPrice();
        r.singleCost = r.count > 0 ? r.totalSpent / r.count : null;
        // 未启用或已结束的订阅不再产生未来费用，理论可省为 0。
        r.monthlySaving = (!s.isActive() || s.isEnded()) ? 0 : s.monthlyCost();
        r.yearlySaving = (!s.isActive() || s.isEnded()) ? 0 : s.monthlyCost() * 12;
        return r;
    }

    // 性价比排行：包含所有已启用订阅（含已过结束日的订阅，由界面标记状态），无期间记录的排前，其余按单次成本从高到低。
    public List<ValueRow> ranking() {
        List<ValueRow> rows = new ArrayList<>();
        for (Subscription s : subDao.list()) {
            if (s.isActive()) rows.add(analyze(s));
        }
        rows.sort(Comparator
            .comparing((ValueRow r) -> r.singleCost == null ? 0 : 1)   // 未使用(0)在前
            .thenComparing(r -> r.singleCost == null ? 0 : -r.singleCost));
        return rows;
    }
}