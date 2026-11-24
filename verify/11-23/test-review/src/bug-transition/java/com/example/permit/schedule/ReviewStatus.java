package com.example.permit.schedule;

/**
 * 審査予定の状態。
 *
 * <pre>
 * RESERVED（予約済み） → CONFIRMED（確定） → DONE（完了）
 *        ↘                    ↘
 *         CANCELLED（取消）     CANCELLED（取消）
 * </pre>
 *
 * 完了・取消のあとは、どの状態にも変えられない。
 */
public enum ReviewStatus {
    RESERVED, CONFIRMED, DONE, CANCELLED;

    public boolean canChangeTo(ReviewStatus next) {
        return switch (this) {
        case RESERVED -> next == CONFIRMED || next == CANCELLED;
        case CONFIRMED, DONE -> next == DONE || next == CANCELLED; // 仕込んだバグ（状態遷移の漏れ）：完了を確定と同じ扱いにした
        case CANCELLED -> false;
        };
    }
}
