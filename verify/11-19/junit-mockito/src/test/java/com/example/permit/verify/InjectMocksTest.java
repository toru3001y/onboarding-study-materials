package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Field;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.permit.schedule.ReviewKind;
import com.example.permit.schedule.ReviewSchedulePlanner;
import com.example.permit.schedule.ReviewerCalendarGateway;

/** @InjectMocks で、モックにしていない引数（Clock）がどうなるか。 */
@ExtendWith(MockitoExtension.class)
class InjectMocksTest {

    @Mock
    ReviewerCalendarGateway gateway;

    @InjectMocks
    ReviewSchedulePlanner planner;

    static Object field(Object target, String name) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }

    @Test
    void モックはコンストラクタに渡されClockはnullになる() throws Exception {
        Object injectedGateway = field(planner, "gateway");
        Object injectedClock = field(planner, "clock");
        System.out.println("[inject] planner.gateway は @Mock と同じか -> " + (injectedGateway == gateway));
        System.out.println("[inject] planner.clock -> " + injectedClock);
        assertSame(gateway, injectedGateway);
        assertNull(injectedClock);

        NullPointerException e = assertThrows(NullPointerException.class,
                () -> planner.plan(LocalDate.of(2026, 11, 20), ReviewKind.DOCUMENT));
        System.out.println("[inject] plan(...) の例外 -> " + e);
        e.printStackTrace(System.out);
    }
}
