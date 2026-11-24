package com.example.permit.verify.inject;

import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import com.example.permit.config.RootConfig;
import com.example.permit.schedule.service.ReviewScheduleService;

/** SpringExtension がテストに Bean を渡す3つの方法：フィールド・コンストラクタ・メソッドの引数。 */
@SpringJUnitConfig(RootConfig.class)
class InjectionStylesTest {

    @Autowired
    ReviewScheduleService fieldService;

    private final ReviewScheduleService constructorService;

    @Autowired
    InjectionStylesTest(ReviewScheduleService constructorService) {
        this.constructorService = constructorService;
    }

    @BeforeEach
    void beforeEach(TestInfo info, ApplicationContext ctx) {
        // ApplicationContext 型の引数は @Autowired なしで受け取れる。JUnit の TestInfo と同じメソッドに並べられる
        System.out.println("[inject] " + info.getDisplayName() + " context=" + System.identityHashCode(ctx));
    }

    @Test
    void 三つの方法で同じBeanが渡る(@Autowired ReviewScheduleService parameterService) {
        System.out.println("[inject] field=" + System.identityHashCode(fieldService)
                + ", constructor=" + System.identityHashCode(constructorService)
                + ", parameter=" + System.identityHashCode(parameterService));
        assertSame(fieldService, constructorService);
        assertSame(fieldService, parameterService);
    }
}
