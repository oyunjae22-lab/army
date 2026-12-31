package kr.armory.item;

/** 조정간. 순서는 리소스팩의 s0 ~ s3 과 같다. */
public enum FireMode {
    SAFE("안전"),
    SEMI("단발"),
    AUTO("연발"),
    BURST("점사");

    public final String label;

    FireMode(String label) {
        this.label = label;
    }

    public FireMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public boolean canFire() {
        return this != SAFE;
    }

    /** 방아쇠를 한 번 당겼을 때 나갈 발수. AUTO 는 누르는 동안 1발씩 반복. */
    public int shotsPerPull(int burst) {
        return switch (this) {
            case SAFE -> 0;
            case SEMI, AUTO -> 1;
            case BURST -> burst;
        };
    }
}
