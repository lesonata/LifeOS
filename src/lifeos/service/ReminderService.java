package lifeos.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lifeos.dao.SubscriptionDao;
import lifeos.model.Subscription;
import lifeos.util.DateUtil;

// 模块负责人：陈创川（续费提醒模块 / 到期扫描）
public class ReminderService {
    private final SubscriptionDao dao = new SubscriptionDao();

    // 未来 days 天内（含今天）到期的生效订阅。
    public List<Subscription> upcoming(int days) {
        LocalDate today = LocalDate.now();
        LocalDate limit = today.plusDays(days);
        List<Subscription> out = new ArrayList<>();
        for (Subscription s : dao.list()) {
            if (!s.isActive()) continue;
            LocalDate r = DateUtil.nextRenewal(s.getStartDate(), s.getCycle(), today);
            if (s.getEndDate() != null && r.isAfter(s.getEndDate())) continue;
            if (!r.isAfter(limit)) {
                s.setNextRenewal(r);
                out.add(s);
            }
        }
        return out;
    }
}