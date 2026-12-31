package kr.armory.item;

import net.minecraft.resources.ResourceLocation;

/** 총기별 제원. 플러그인 config.yml 의 damage / range / zoom 을 옮겼다. */
public enum GunType {
    K2C1("k2c1", "K2C1 소총", 30, 6.0F, 100.0D, 0.5F, 3, 85L),
    AK12("ak12", "AK-12 자동보총", 30, 6.0F, 100.0D, 0.5F, 2, 80L);

    public final String key;
    public final String displayName;
    public final int magSize;
    public final float damage;
    public final double range;
    /** 조준 시 시야 축소 비율 (0 ~ 0.8). */
    public final float zoom;
    /** 점사 발수. K2C1 은 3점사, AK-12 는 2점사. */
    public final int burst;
    /** 연발 발사 간격(ms). */
    public final long intervalMs;

    GunType(String key, String displayName, int magSize, float damage,
            double range, float zoom, int burst, long intervalMs) {
        this.key = key;
        this.displayName = displayName;
        this.magSize = magSize;
        this.damage = damage;
        this.range = range;
        this.zoom = zoom;
        this.burst = burst;
        this.intervalMs = intervalMs;
    }

    /** 플러그인 리소스팩이 쓰던 item_model 식별자 (예: k2c1:s1_f0_hip). */
    public ResourceLocation modelId(FireMode mode, int frame, boolean aiming) {
        return ResourceLocation.fromNamespaceAndPath(
                key, "s" + mode.ordinal() + "_f" + frame + (aiming ? "_aim" : "_hip"));
    }
}
