package com.fitness.common;

/** 根据积分同步会员等级。 */
public final class MemberLevel {
    private MemberLevel() {
    }

    public static String forPoints(int points) {
        if (points >= 6000) {
            return "黑金会员";
        }
        if (points >= 3000) {
            return "金卡会员";
        }
        if (points >= 1000) {
            return "银卡会员";
        }
        return "普通会员";
    }
}
