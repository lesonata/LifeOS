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
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    // 月均成本：把任意周期价格折算成每月，便于横向比较（组长口径）。
    public double monthlyCost() {
        return price / cycle.months;
    }
}