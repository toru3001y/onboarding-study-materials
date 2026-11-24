package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockingDetails;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.permit.schedule.ReviewerCalendarGateway;

/** 外側のクラスの @Mock は、@Nested の内側のテストでも初期化されるか。 */
@ExtendWith(MockitoExtension.class)
class MockitoNestedTest {

    @Mock
    ReviewerCalendarGateway gateway;

    @Nested
    class 内側 {

        @Test
        void 外側のMockが使える() {
            System.out.println("[nested-mock] 内側から見た外側の @Mock -> " + gateway
                    + "（モックか: " + mockingDetails(gateway).isMock() + "）");
            assertTrue(mockingDetails(gateway).isMock());
        }
    }
}
