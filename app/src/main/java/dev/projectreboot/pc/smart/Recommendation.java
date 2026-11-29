package dev.projectreboot.pc.smart;

/** One explainable recommendation: value + why + optional warning. */
public final class Recommendation {
    public final String code;
    public final int value;
    public final String unit;
    public final String reasonCode;
    public final String warningCode;
    public final int warningArg;

    public Recommendation(String code, int value, String unit, String reasonCode) {
        this(code, value, unit, reasonCode, null, 0);
    }

    public Recommendation(String code, int value, String unit, String reasonCode,
                          String warningCode, int warningArg) {
        this.code = code;
        this.value = value;
        this.unit = unit;
        this.reasonCode = reasonCode;
        this.warningCode = warningCode;
        this.warningArg = warningArg;
    }
}
