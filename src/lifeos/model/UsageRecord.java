package lifeos.model;

import java.time.LocalDate;

// 模块负责人：卢玉松（数据设计 / 使用记录实体）
public class UsageRecord {
    private int id;
    private int subscriptionId;
    private LocalDate useDate;
    private int duration;

    public UsageRecord() {}

    public UsageRecord(int id, int subscriptionId, LocalDate useDate, int duration) {
        this.id = id;
        this.subscriptionId = subscriptionId;
        this.useDate = useDate;
        this.duration = duration;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getSubscriptionId() { return subscriptionId; }
    public void setSubscriptionId(int subscriptionId) { this.subscriptionId = subscriptionId; }
    public LocalDate getUseDate() { return useDate; }
    public void setUseDate(LocalDate useDate) { this.useDate = useDate; }
    public int getDuration() { return duration; }
    public void setDuration(int duration) { this.duration = duration; }
}