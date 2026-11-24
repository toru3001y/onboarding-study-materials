package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.exceptions.base.MockitoException;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.permit.schedule.Reservation;
import com.example.permit.schedule.ReviewKind;
import com.example.permit.schedule.ReviewSchedulePlanner;
import com.example.permit.schedule.ReviewerCalendarGateway;

/** スタブしていないメソッドの戻り値、モックにできない型、スタブにできない例外。 */
@ExtendWith(MockitoExtension.class)
class MockitoBehaviorTest {

    /** 戻り値の型ごとの既定値を見るためだけのインターフェース。 */
    interface DefaultsProbe {
        String text();

        int primitiveInt();

        Integer boxedInt();

        boolean primitiveBoolean();

        List<String> list();

        Collection<String> collection();

        Set<String> set();

        Map<String, String> map();

        Optional<String> optional();

        Stream<String> stream();

        Duration duration();

        LocalDate localDate();

        Reservation reservation();

        String[] array();
    }

    @Mock
    DefaultsProbe probe;

    @Mock
    ReviewerCalendarGateway gateway;

    static void show(String label, Object value) {
        System.out.println("[mockito] " + label + " -> " + value);
    }

    static String describe(Object value) {
        return value == null ? "null" : value + "（" + value.getClass().getName() + "）";
    }

    @Test
    void スタブしていないメソッドの戻り値() {
        show("String", describe(probe.text()));
        show("int", describe(probe.primitiveInt()));
        show("Integer", describe(probe.boxedInt()));
        show("boolean", describe(probe.primitiveBoolean()));
        show("List", describe(probe.list()));
        show("Collection", describe(probe.collection()));
        show("Set", describe(probe.set()));
        show("Map", describe(probe.map()));
        show("Optional", describe(probe.optional()));
        show("Stream", probe.stream() == null ? "null" : "Stream（要素数 " + probe.stream().count() + "）");
        show("Duration", describe(probe.duration()));
        show("LocalDate", describe(probe.localDate()));
        show("Reservation（record）", describe(probe.reservation()));
        show("String[]", describe(probe.array()));
        show("toString()", probe.toString());
        show("ReviewerCalendarGateway#findAvailableReviewers", describe(gateway.findAvailableReviewers(LocalDate.of(2026, 11, 20), ReviewKind.DOCUMENT)));
    }

    @Test
    void recordはfinalなのでモックにできない() {
        MockitoException e = assertThrows(MockitoException.class, () -> mock(Reservation.class));
        show("mock(Reservation.class) の例外", e.getClass().getName() + "\n" + e.getMessage());
    }

    @Test
    void finalでないクラスならモックにできる() {
        ReviewSchedulePlanner plannerMock = mock(ReviewSchedulePlanner.class);
        show("mock(ReviewSchedulePlanner.class) のクラス", plannerMock.getClass().getName());
        show("そのモックの plan(...) の戻り値", plannerMock.plan(LocalDate.of(2026, 11, 20), ReviewKind.DOCUMENT));
    }

    @Test
    void 宣言していないチェック例外はthenThrowに渡せない() {
        MockitoException e = assertThrows(MockitoException.class,
                () -> when(gateway.findAvailableReviewers(any(), any())).thenThrow(new IOException("接続できません")));
        show("thenThrow(new IOException(...)) の例外", e.getClass().getName() + "\n" + e.getMessage());
    }

    @Test
    void 同じ日を指定したスタブは何度呼んでも同じ値を返す() {
        LocalDate date = LocalDate.of(2026, 11, 20);
        when(gateway.findAvailableReviewers(date, ReviewKind.DOCUMENT)).thenReturn(List.of("R-01"));

        show("1回目", gateway.findAvailableReviewers(date, ReviewKind.DOCUMENT));
        show("2回目", gateway.findAvailableReviewers(date, ReviewKind.DOCUMENT));
    }
}
