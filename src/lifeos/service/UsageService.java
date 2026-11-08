package lifeos.service;

import java.time.LocalDate;
import java.util.List;
import lifeos.dao.UsageRecordDao;
import lifeos.model.UsageRecord;

// 模块负责人：成员B（使用记录 / 低摩擦打卡 / 批量补录 / 编辑时长）
// 数据视为估算值，决策对误差不敏感（设计约定）。
public class UsageService {
    private final UsageRecordDao dao = new UsageRecordDao();

    // 一键「记一次」：不填任何东西，次数+1（时长0）。
    public void record(int subscriptionId) {
        dao.insert(subscriptionId, LocalDate.now(), 0);
    }

    // 新增带日期/时长的记录。
    public void addRecord(int subscriptionId, LocalDate date, int duration) {
        if (date == null) throw new IllegalArgumentException("日期不能为空");
        if (date.isAfter(LocalDate.now())) throw new IllegalArgumentException("使用日期不能晚于今天");
        if (duration < 0) throw new IllegalArgumentException("时长不能为负");
        dao.insert(subscriptionId, date, duration);
    }

    // 编辑某条记录的日期/时长。
    public void update(UsageRecord r) {
        if (r.getUseDate() == null) throw new IllegalArgumentException("日期不能为空");
        if (r.getUseDate().isAfter(LocalDate.now())) throw new IllegalArgumentException("使用日期不能晚于今天");
        if (r.getDuration() < 0) throw new IllegalArgumentException("时长不能为负");
        dao.update(r.getId(), r.getUseDate(), r.getDuration());
    }

    public void delete(int id) {
        dao.delete(id);
    }

    // 每周批量补录：勾选的订阅各记一次。
    public void batch(List<Integer> subscriptionIds) {
        for (int id : subscriptionIds) record(id);
    }

    public int count(int subscriptionId) {
        return dao.countBySub(subscriptionId);
    }

    public int totalDuration(int subscriptionId) {
        return dao.listBySub(subscriptionId).stream().mapToInt(UsageRecord::getDuration).sum();
    }

    public List<UsageRecord> history(int subscriptionId) {
        return dao.listBySub(subscriptionId);
    }
}
