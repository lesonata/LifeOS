package lifeos.model;

// 模块负责人：成员A（数据库实体 / 月度实际支出）
// ym 格式 'yyyy-MM'，用于手动登记月度实际支出，供月度/年度统计优先使用。
public class MonthlySpend {
    private String ym;
    private double amount;
    private String note;

    public MonthlySpend() {}

    public MonthlySpend(String ym, double amount, String note) {
        this.ym = ym;
        this.amount = amount;
        this.note = note;
    }

    public String getYm() { return ym; }
    public void setYm(String ym) { this.ym = ym; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}