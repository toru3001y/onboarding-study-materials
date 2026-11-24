package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.logging.ConsoleHandler;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.ClassUtils;
import org.springframework.validation.beanvalidation.OptionalValidatorFactoryBean;
import org.springframework.web.context.WebApplicationContext;

import com.example.permit.config.RootConfig;
import com.example.permit.config.WebConfig;

@SpringJUnitWebConfig(classes = { RootConfig.class, WebConfig.class })
class MistakeTest {

    /** 参照を保持しないと Logger が GC で回収され、設定が消えることがあるので static に持つ。 */
    private static final Logger VALIDATOR_LOGGER = Logger.getLogger(OptionalValidatorFactoryBean.class.getName());

    static final String INVALID = "{\"receiptNo\":\"X-1\",\"reviewDate\":null,\"reviewer\":\"\"}";

    /** OptionalValidatorFactoryBean の debug ログ（JUL の FINE）を標準エラーに出す。コンテキストの作成より前に呼ぶ。 */
    @BeforeAll
    static void enableDebugLog() {
        ConsoleHandler handler = new ConsoleHandler();
        handler.setLevel(Level.FINE);
        VALIDATOR_LOGGER.setLevel(Level.FINE);
        VALIDATOR_LOGGER.addHandler(handler);
    }

    @Test
    void クラスパスにある検証API() {
        ClassLoader cl = getClass().getClassLoader();
        System.out.println("[classpath] javax.validation.Validator = " + ClassUtils.isPresent("javax.validation.Validator", cl));
        System.out.println("[classpath] jakarta.validation.Validator = " + ClassUtils.isPresent("jakarta.validation.Validator", cl));
        System.out.println("[classpath] org.hibernate.validator.HibernateValidator = "
                + ClassUtils.isPresent("org.hibernate.validator.HibernateValidator", cl));
    }

    @Test
    void javaxのAPIからは実装が見つからない() {
        // OptionalValidatorFactoryBean が debug ログだけを出して握りつぶす例外を、同じ入口（javax.validation.Validation）で再現する
        var ex = org.junit.jupiter.api.Assertions.assertThrows(javax.validation.ValidationException.class,
                javax.validation.Validation::buildDefaultValidatorFactory);
        System.out.println("[javax Validation] " + ex.getClass().getName() + ": " + ex.getMessage());
        // jakarta 側の入口からは HV 7.0.7 が見つかるが、EL が javax.el（org.glassfish:jakarta.el 3.0.4）のままなので初期化に失敗する
        var jex = org.junit.jupiter.api.Assertions.assertThrows(jakarta.validation.ValidationException.class,
                jakarta.validation.Validation::buildDefaultValidatorFactory);
        System.out.println("[jakarta Validation] " + jex.getClass().getName() + ": " + jex.getMessage());
        System.out.println("[classpath] javax.el.ExpressionFactory = "
                + ClassUtils.isPresent("javax.el.ExpressionFactory", getClass().getClassLoader()));
        System.out.println("[classpath] jakarta.el.ExpressionFactory = "
                + ClassUtils.isPresent("jakarta.el.ExpressionFactory", getClass().getClassLoader()));
    }

    @Test
    void 起動は成功し_入力エラーのJSONがそのまま登録される(WebApplicationContext wac) throws Exception {
        System.out.println("[mvcValidator] " + wac.getBean("mvcValidator").getClass().getName());
        var mvc = MockMvcBuilders.webAppContextSetup(wac).build();
        var r = Show.print("POST invalid (HV 7.0.7 + javax annotations)", mvc.perform(post("/review-schedules")
                .contentType(MediaType.APPLICATION_JSON).content(INVALID))
                .andExpect(status().isCreated()).andReturn());
        assertEquals(null, r.getResolvedException());
    }
}
