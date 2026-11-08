package lifeos.service;

import java.time.LocalDate;
import java.util.List;
import lifeos.dao.UsageRecordDao;
import lifeos.model.UsageRecord;

// 模块负责人：成员B（使用记录 / 低摩擦打卡 / 批量补录）
// 数据视为估算值，决策对误差不敏感（设计约定）。
public class UsageService {
    private final UsageRecordDao dao = new UsageRecordDao();

    // 一键「记一次」：不填任何东西，次数+1。
    public void record(int subscriptionId) {
        dao.insert(subscriptionId, LocalDate.now(), 0);
    }

    // 每周批量补录：勾选的订阅各记一次。
    public void batch(List<Integer> subscriptionIds) {
        for (int id : subscriptionIds) record(id);
    }

    public int count(int subscriptionId) {
        return dao.countBySub(subscriptionId);
    }

    public List<UsageRecord> history(int subscriptionId) {
        return dao.listBySub(subscriptionId);
    }
}