package com.example.permit.verify.cache;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.ContextHierarchy;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

/** C10 と同じ2階層。 */
@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextHierarchy({
        @ContextConfiguration(classes = RootConfig.class),
        @ContextConfiguration(classes = WebConfig.class) })
class C11HierarchyBTest {

    @Test
    void コンテキストを表示する(ApplicationContext ctx) {
        Ctx.print(getClass(), ctx);
    }
}
