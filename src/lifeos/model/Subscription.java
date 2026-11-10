package lifeos.model;

import java.time.LocalDate;

// 模块负责人：成员A（数据库实体 / 订阅管理）
// 周期与日期推算逻辑见 util.DateUtil（组长）。
public class Subscription {
    private int id;
    private String name;
    private int categoryId;
    private String categoryName; // 仅用于列表显示（join 得到）
    private double price;
    private Cycle cycle;
    private LocalDate startDate;
    private LocalDate nextRenewal;
    private LocalDate endDate; // null = 长期未取消
    private boolean active;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public Cycle getCycle() { return cycle; }
    public void setCycle(Cycle cycle) { this.cycle = cycle; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getNextRenewal() { return nextRenewal; }
    public void setNextRenewal(LocalDate nextRenewal) { this.nextRenewal = nextRenewal; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    // 是否已结束（取消）：结束日存在且早于今天。
    public boolean isEnded() { return endDate != null && endDate.isBefore(LocalDate.now()); }
    public boolean isEffectiveOn(LocalDate date) {
        return active && !startDate.isAfter(date)
            && (endDate == null || !endDate.isBefore(date));
    }
    // 统计/预测的截止日：有结束日取结束日，否则取给定上限。
    public LocalDate capTo(LocalDate to) { return (endDate != null && endDate.isBefore(to)) ? endDate : to; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    // 月均成本：把任意周期价格折算成每月，便于横向比较（组长口径）。
    public double monthlyCost() {
        return price / cycle.months;
    }
}