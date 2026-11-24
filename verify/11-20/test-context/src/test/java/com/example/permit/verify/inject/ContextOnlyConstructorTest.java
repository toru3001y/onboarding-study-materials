package com.example.permit.verify.inject;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

/** コンストラクタの引数が WebApplicationContext だけなら、@Autowired なしで受け取れるか。 */
@SpringJUnitWebConfig({ RootConfig.class, WebConfig.class })
class ContextOnlyConstructorTest {

    private final WebApplicationContext wac;

    ContextOnlyConstructorTest(WebApplicationContext wac) {
        this.wac = wac;
    }

    @Test
    void Autowiredなしでも受け取れる() {
        System.out.println("[inject] @Autowired なしのコンストラクタで受け取った WebApplicationContext=" + System.identityHashCode(wac));
        assertNotNull(wac);
    }
}
