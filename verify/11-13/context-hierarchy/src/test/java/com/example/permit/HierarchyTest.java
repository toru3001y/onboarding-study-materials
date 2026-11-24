package com.example.permit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.ContextHierarchy;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;
import com.example.permit.service.ReceiptNumberService;
import com.example.permit.web.ContextReportController;

/** AppInitializer と同じ親子関係を、spring-test の @ContextHierarchy で作る。 */
@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextHierarchy({
        @ContextConfiguration(classes = RootConfig.class),
        @ContextConfiguration(classes = WebConfig.class) })
class HierarchyTest {

    @Autowired
    WebApplicationContext servletContext; // テストクラスに注入されるのは子（最下位）のコンテキスト

    @Test
    void 子の親はRootである() {
        WebApplicationContext root = (WebApplicationContext) servletContext.getParent();
        System.out.println("servlet=" + servletContext.getDisplayName() + ", parent=" + root.getDisplayName()
                + ", parent of root=" + root.getParent());
        assertTrue(root.containsLocalBean("receiptNumberService"));
        assertFalse(servletContext.containsLocalBean("receiptNumberService"));
    }

    @Test
    void 子からは親のBeanを取得できる_ControllerにはRootのServiceが注入される() {
        ReceiptNumberService fromChild = servletContext.getBean(ReceiptNumberService.class);
        ReceiptNumberService inRoot = servletContext.getParent().getBean(ReceiptNumberService.class);
        assertSame(inRoot, fromChild);
        assertTrue(servletContext.containsLocalBean("contextReportController"));
    }

    @Test
    void 親からは子のBeanが見えない() {
        String[] names = servletContext.getParent().getBeanNamesForType(ContextReportController.class);
        assertEquals(0, names.length);
        assertFalse(servletContext.getParent().containsBean("contextReportController"));
    }
}
