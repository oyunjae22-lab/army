package kr.armory.item;

import net.minecraft.resources.Identifier;

/** 총기별 제원. 플러그인 config.yml 의 damage / range / zoom 을 옮겼다. */
public enum GunType {
    K2C1("k2c1", "K2C1 소총", 30, 13.0F, 100.0D, 0.5F, 3, 750L),
    AK12("ak12", "AK-12 자동보총", 30, 10.0F, 100.0D, 0.5F, 1, 750L);

    public final String key;
    public final String displayName;
    public final int magSize;
    public final float damage;
    public final double range;
    /** 조준 시 시야 축소 비율 (0 ~ 0.8). */
    public final float zoom;
    /** 점사 발수. K2C1 은 3점사, AK-12 는 점사 없음. */
    public final int burst;
    /** 분당 발사 수. */
    public final long rpm;

    GunType(String key, String displayName, int magSize, float damage,
            double range, float zoom, int burst, long rpm) {
        this.key = key;
        this.displayName = displayName;
        this.magSize = magSize;
        this.damage = damage;
        this.range = range;
        this.zoom = zoom;
        this.burst = burst;
        this.rpm = rpm;
    }

}
