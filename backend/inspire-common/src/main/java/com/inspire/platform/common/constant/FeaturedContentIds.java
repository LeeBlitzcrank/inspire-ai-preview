/**
 * 文件：backend/inspire-common/src/main/java/com/inspire/platform/common/constant/FeaturedContentIds.java
 * 所属模块：公共基础能力
 * 主要职责：定义首页固定精选灵感的 ID 范围
 * 维护说明：该范围与 DemoDataSeeder 的固定 ID 段保持一致，应用层禁止修改和删除。
 * INSPIRE_FILE_HEADER
 */
package com.inspire.platform.common.constant;

public final class FeaturedContentIds {

    public static final int COUNT = 100;
    public static final long FIRST_INSPIRE_ID = 100_000_000_000_100_000L;
    public static final long LAST_INSPIRE_ID = FIRST_INSPIRE_ID + COUNT - 1;

    private FeaturedContentIds() {
    }

    public static boolean contains(Long id) {
        return id != null && id >= FIRST_INSPIRE_ID && id <= LAST_INSPIRE_ID;
    }
}
