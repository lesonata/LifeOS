package lifeos.service;

import java.time.LocalDate;
import java.util.List;
import lifeos.dao.CategoryDao;
import lifeos.dao.SubscriptionDao;
import lifeos.model.Subscription;
import lifeos.util.DateUtil;

// 模块负责人：卢玉松（订阅管理模块 / 业务与输入校验）
// 续费日推算调用 util.DateUtil（张佳乐）。
public class SubscriptionService {
    private final SubscriptionDao dao = new SubscriptionDao();
    private final CategoryDao categoryDao = new CategoryDao();

    // 查询订阅列表，并按当前日期动态计算下次续费日（未启用或超过结束日时置为 null，仅用于展示）。
    public List<Subscription> list() {
        List<Subscription> subscriptions = dao.list();
        LocalDate today = LocalDate.now();
        for (Subscription s : subscriptions) {
            LocalDate renewal = DateUtil.nextRenewal(s.getStartDate(), s.getCycle(), today);
            if (!s.isActive() || (s.getEndDate() != null && renewal.isAfter(s.getEndDate()))) {
                renewal = null;
            }
            s.setNextRenewal(renewal);
        }
        return subscriptions;
    }

    private void validate(Subscription s) {
        if (s == null)
            throw new IllegalArgumentException("订阅信息不能为空");
        if (s.getName() == null || s.getName().trim().isEmpty())
            throw new IllegalArgumentException("订阅名称不能为空");
        if (!Double.isFinite(s.getPrice()) || s.getPrice() <= 0)
            throw new IllegalArgumentException("价格必须大于 0");
        if (s.getCycle() == null)
            throw new IllegalArgumentException("请选择付费周期");
        if (s.getStartDate() == null)
            throw new IllegalArgumentException("请选择起始日期");
        if (s.getEndDate() != null && s.getEndDate().isBefore(s.getStartDate()))
            throw new IllegalArgumentException("结束日不能早于起始日");
        boolean catExists = categoryDao.list().stream()
            .anyMatch(c -> c.getId() == s.getCategoryId());
        if (!catExists)
            throw new IllegalArgumentException("所选分类不存在，请先创建分类");
    }

    // 新增订阅；数据库 next_renewal 字段非空，这里始终保存推算出的续费日。
    public void add(Subscription s) {
        validate(s);
        s.setName(s.getName().trim());
        s.setNextRenewal(DateUtil.nextRenewal(s.getStartDate(), s.getCycle(), LocalDate.now()));
        s.setActive(true);
        dao.insert(s);
    }

    // 修改订阅；同样重新推算并保存非空的 next_renewal。
    public void update(Subscription s) {
        validate(s);
        s.setName(s.getName().trim());
        s.setNextRenewal(DateUtil.nextRenewal(s.getStartDate(), s.getCycle(), LocalDate.now()));
        dao.update(s);
    }

    public void delete(int id) {
        dao.delete(id);
    }

    public double monthlyTotal() {
        LocalDate today = LocalDate.now();
        double total = 0;
        for (Subscription s : dao.list()) {
            if (s.isEffectiveOn(today)) total += s.monthlyCost();
        }
        return total;
    }
}
