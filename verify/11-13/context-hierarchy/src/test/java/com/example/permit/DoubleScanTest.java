package com.example.permit;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.ContextHierarchy;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;
import com.example.permit.service.ReceiptNumberService;
import com.example.permit.web.ContextReportController;

/** Servlet Context でも service パッケージをスキャンした状態（double-scan）。 */
@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextHierarchy({
        @ContextConfiguration(classes = RootConfig.class),
        @ContextConfiguration(classes = WebConfig.class) })
@ActiveProfiles("double-scan")
class DoubleScanTest {

    @Autowired
    WebApplicationContext servletContext;

    @Test
    void 同じクラスのBeanが親と子に1つずつできる() {
        Object inRoot = servletContext.getParent().getBean(ReceiptNumberService.class);
        Object inChild = servletContext.getBean(ReceiptNumberService.class);
        System.out.println("root=@" + Integer.toHexString(System.identityHashCode(inRoot))
                + ", child=@" + Integer.toHexString(System.identityHashCode(inChild)));
        assertTrue(servletContext.containsLocalBean("receiptNumberService"));
        assertTrue(servletContext.getParent().containsLocalBean("receiptNumberService"));
        assertNotSame(inRoot, inChild);
    }

    @Test
    void Controllerには子の側のServiceが注入される() {
        ContextReportController controller = servletContext.getBean(ContextReportController.class);
        Object injected = ReflectionTestUtils.getField(controller, "receiptNumberService");
        assertSame(servletContext.getBean(ReceiptNumberService.class), injected);
        assertNotSame(servletContext.getParent().getBean(ReceiptNumberService.class), injected);
    }
}
