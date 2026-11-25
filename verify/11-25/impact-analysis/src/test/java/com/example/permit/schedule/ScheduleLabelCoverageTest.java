package com.example.permit.schedule;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * すべての状態に表示名があるか。
 * messages.properties のキーは文字列なので、Java の検索やコンパイラでは見つからない。定数を足したときに、このテストで気づく。
 */
class ScheduleLabelCoverageTest {

    private final ScheduleLabels labels = new ScheduleLabels(Messages.create());

    @ParameterizedTest
    @EnumSource(ScheduleStatus.class)
    void すべての状態に表示名がある(ScheduleStatus status) {
        String label = labels.label(status);
        System.out.println("[label] " + status + "=" + label);
        assertFalse(label.isBlank());
    }
}
