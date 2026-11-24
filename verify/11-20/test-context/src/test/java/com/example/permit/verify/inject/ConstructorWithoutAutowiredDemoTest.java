package com.example.permit.verify.inject;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;
import com.example.permit.schedule.service.ReviewScheduleService;

/**
 * 失敗を見せるテスト（-Pfailure-demo で動かす）。
 * ふつうの Bean ならコンストラクタが1つなら @Autowired を省けるが、テストクラスではどうなるか。
 * 1つめの引数（WebApplicationContext）は @Autowired なしで受け取れる（ContextOnlyConstructorTest）。2つめの Service はどうか。
 */
@Tag("failure-demo")
@SpringJUnitWebConfig({ RootConfig.class, WebConfig.class })
class ConstructorWithoutAutowiredDemoTest {

    private final ReviewScheduleService service;

    ConstructorWithoutAutowiredDemoTest(WebApplicationContext wac, ReviewScheduleService service) {
        this.service = service;
    }

    @Test
    void コンストラクタにAutowiredを付けない() {
        System.out.println("[failure-demo] ここまで来たら、引数が解決できた: " + service);
    }
}
