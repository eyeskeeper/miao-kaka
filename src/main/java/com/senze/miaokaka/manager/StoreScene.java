package com.senze.miaokaka.manager;

/**
 * 上传场景：key 前缀、目标桶、大小配额的单一事实源。
 *
 * 调用方只声明场景，不再传 module 字符串与 isPrivate 布尔——
 * 前缀拼错、公有私有矛盾组合、配额漏配这类问题由封闭集合在编译期兜住。
 * 新增业务场景时在此加一个枚举项即可，Manager 无需改动。
 *
 * 注意：走 multipart 上传的场景配额不应超过 application.yml 的
 * spring.servlet.multipart.max-file-size，否则请求会在到达 Manager 之前
 * 就被 Spring 以更生硬的方式拒绝。
 *
 * @author <a href="https://github.com/eyeskeeper">冉森</a>
 */
public enum StoreScene {

    /** 用户头像 */
    AVATAR("avatar", false, 2L << 20, "头像图片"),

    /** 打卡上传图片 */
    CHECK_IN("duel", true, 5L << 20, "打卡图片"),

    /** 审核上传图片 */
    AUDIT("audit", true, 5L << 20, "审核图片"),

    /** 邀请海报图片 */
    POST("poster", false ,5L << 20, "邀请海报");



    /** key 的业务前缀 */
    private final String prefix;

    /** 是否入私有桶（false 走公有桶） */
    private final boolean privateBucket;

    /** 大小配额（字节） */
    private final long maxBytes;

    /** 报错信息里展示的中文名 */
    private final String label;

    StoreScene(String prefix, boolean privateBucket, long maxBytes, String label) {
        this.prefix = prefix;
        this.privateBucket = privateBucket;
        this.maxBytes = maxBytes;
        this.label = label;
    }

    public String prefix() {
        return prefix;
    }

    public boolean privateBucket() {
        return privateBucket;
    }

    public long maxBytes() {
        return maxBytes;
    }

    public String label() {
        return label;
    }
}
