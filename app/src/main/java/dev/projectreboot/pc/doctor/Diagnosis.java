package dev.projectreboot.pc.doctor;

/** A diagnosis produced entirely on-device from the real runtime log. */
public final class Diagnosis {
    public final String code;
    public final String evidence;

    public Diagnosis(String code, String evidence) {
        this.code = code;
        this.evidence = evidence;
    }
}
