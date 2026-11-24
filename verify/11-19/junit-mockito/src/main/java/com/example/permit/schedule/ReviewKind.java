package com.example.permit.schedule;

/** 審査の種類。種類ごとに、今日から何日後から予約できるか（準備にかかる日数）が決まっている。 */
public enum ReviewKind {
    DOCUMENT(1),
    INTERVIEW(5),
    ONSITE(7);

    private final int leadDays;

    ReviewKind(int leadDays) {
        this.leadDays = leadDays;
    }

    public int leadDays() {
        return leadDays;
    }
}
