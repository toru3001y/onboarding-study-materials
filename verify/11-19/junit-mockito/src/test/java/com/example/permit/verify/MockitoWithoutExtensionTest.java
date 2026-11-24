package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.mockito.Mock;

import com.example.permit.schedule.ReviewerCalendarGateway;

/** @ExtendWith(MockitoExtension.class) を付け忘れると、@Mock のフィールドはどうなるか。 */
class MockitoWithoutExtensionTest {

    @Mock
    ReviewerCalendarGateway gateway;

    @Test
    void 拡張を登録しないとMockのフィールドはnullのまま() {
        System.out.println("[no-extension] @Mock のフィールド -> " + gateway);
        assertNull(gateway);
    }
}
