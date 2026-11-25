package com.example.permit.schedule;

import java.util.Locale;

import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

/** 状態の表示名。キーは "schedule.status." + 定数名（messages.properties）。 */
@Component
public class ScheduleLabels {

    private final MessageSource messages;

    public ScheduleLabels(MessageSource messages) {
        this.messages = messages;
    }

    public String label(ScheduleStatus status) {
        return messages.getMessage("schedule.status." + status.name(), null, Locale.JAPAN);
    }
}
