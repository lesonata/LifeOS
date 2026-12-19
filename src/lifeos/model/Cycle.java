package lifeos.model;

// 模块负责人：张佳乐（组长 / 系统总体设计 / 付费周期枚举）
// 月/季/年三种周期，统一折算月数，供成本折算与续费推算共用。
public enum Cycle {
    MONTH(1, "月付"),
    QUARTER(3, "季付"),
    YEAR(12, "年付");

    public final int months;
    public final String label;

    Cycle(int months, String label) {
        this.months = months;
        this.label = label;
    }

    public static Cycle fromName(String name) {
        for (Cycle c : values()) {
            if (c.name().equalsIgnoreCase(name)) return c;
        }
        throw new IllegalArgumentException("未知周期: " + name);
    }

    @Override
    public String toString() {
        return label;
    }
}