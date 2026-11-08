package lifeos.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lifeos.dao.SubscriptionDao;
import lifeos.model.Subscription;

// 模块负责人：成员B（续费提醒 / 到期扫描）
public class ReminderService {
    private final SubscriptionDao dao = new SubscriptionDao();

    // 未来 days 天内（含今天）到期的生效订阅。
    public List<Subscription> upcoming(int days) {
        LocalDate today = LocalDate.now();
        LocalDate limit = today.plusDays(days);
        List<Subscription> out = new ArrayList<>();
        for (Subscription s : dao.list()) {
            if (!s.isActive()) continue;
            LocalDate r = s.getNextRenewal();
            if (r != null && !r.isBefore(today) && !r.isAfter(limit)) out.add(s);
        }
        return out;
    }
}