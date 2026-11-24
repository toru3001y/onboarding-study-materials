package com.example.permit.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import com.example.permit.review.AdviceLog;
import com.example.permit.review.NoticeWriter;
import com.example.permit.review.ReviewService;
import com.example.permit.review.RoleHolder;
import com.example.permit.review.unregistered.UnregisteredAspect;

class AdviceTest {

    private static AnnotationConfigApplicationContext context(Class<?> config, String role) {
        var ctx = new AnnotationConfigApplicationContext(config);
        ctx.getBean(RoleHolder.class).setRole(role);
        return ctx;
    }

    @Test
    void 審査担当者なら承認できる() {
        try (var ctx = context(Configs.JdkConfig.class, "REVIEWER")) {
            assertEquals("R-0001:APPROVED", ctx.getBean(ReviewService.class).approve("R-0001"));
            assertEquals(List.of("reviewerOnly:approve"), ctx.getBean(AdviceLog.class).entries());
        }
    }

    @Test
    void 申請者は承認できない() {
        try (var ctx = context(Configs.JdkConfig.class, "APPLICANT")) {
            var ex = assertThrows(SecurityException.class, () -> ctx.getBean(ReviewService.class).approve("R-0001"));
            System.out.println("approve as APPLICANT: " + ex);
        }
    }

    @Test
    void インターフェースのメソッドにだけ付けた注釈にannotation指定子はマッチしない() {
        for (Class<?> config : List.of(Configs.JdkConfig.class, Configs.CglibConfig.class)) {
            try (var ctx = context(config, "APPLICANT")) {
                String result = ctx.getBean(ReviewService.class).reject("R-0001");
                List<String> entries = ctx.getBean(AdviceLog.class).entries();
                System.out.println("[" + config.getSimpleName() + "] reject as APPLICANT: " + result + ", advice=" + entries);
                assertEquals("R-0001:REJECTED", result);
                assertEquals(List.of(), entries);
            }
        }
    }

    @Test
    void 自己呼び出しではアドバイスが動かない() {
        for (Class<?> config : List.of(Configs.JdkConfig.class, Configs.CglibConfig.class)) {
            try (var ctx = context(config, "APPLICANT")) {
                List<String> results = ctx.getBean(ReviewService.class).approveAll(List.of("R-0001", "R-0002"));
                List<String> entries = ctx.getBean(AdviceLog.class).entries();
                System.out.println("[" + config.getSimpleName() + "] approveAll as APPLICANT: " + results + ", advice=" + entries);
                assertEquals(List.of("R-0001:APPROVED", "R-0002:APPROVED"), results);
                assertEquals(List.of(), entries);
            }
        }
    }

    @Test
    void インターフェースのないBeanにもCGLIBでアドバイスが掛かる() {
        try (var ctx = context(Configs.JdkConfig.class, "APPLICANT")) {
            var ex = assertThrows(SecurityException.class, () -> ctx.getBean(NoticeWriter.class).write("R-0001"));
            System.out.println("write as APPLICANT: " + ex);
        }
    }

    @Test
    void finalメソッドにはCGLIBでもアドバイスが掛からない() {
        try (var ctx = context(Configs.JdkConfig.class, "APPLICANT")) {
            String result = ctx.getBean(NoticeWriter.class).rewrite("R-0001");
            List<String> entries = ctx.getBean(AdviceLog.class).entries();
            System.out.println("rewrite (final) as APPLICANT: " + result + ", advice=" + entries);
            assertEquals("通知書（再） R-0001", result);
            assertEquals(List.of(), entries);
        }
    }

    @Test
    void 正常終了したときのアドバイスの順番() {
        try (var ctx = context(Configs.JdkConfig.class, "REVIEWER")) {
            ctx.getBean(ReviewService.class).status("R-0001");
            List<String> entries = ctx.getBean(AdviceLog.class).entries();
            System.out.println("status(R-0001) advice order: " + entries);
            assertEquals(List.of("around:前", "before", "afterReturning:R-0001:UNDER_REVIEW", "after", "around:後（正常）"),
                    entries);
        }
    }

    @Test
    void 例外のときのアドバイスの順番() {
        try (var ctx = context(Configs.JdkConfig.class, "REVIEWER")) {
            assertThrows(IllegalArgumentException.class, () -> ctx.getBean(ReviewService.class).status("X-1"));
            List<String> entries = ctx.getBean(AdviceLog.class).entries();
            System.out.println("status(X-1) advice order: " + entries);
            assertEquals(List.of("around:前", "before", "afterThrowing:IllegalArgumentException", "after",
                    "around:後（例外 IllegalArgumentException）"), entries);
        }
    }

    @Test
    void ComponentのないAspectはスキャンしても動かない() {
        // UnregisteredAspect は ReviewService の全メソッドの前で例外を投げる。動いていれば status が失敗する
        try (var ctx = context(Configs.JdkConfig.class, "REVIEWER")) {
            assertEquals("R-0001:UNDER_REVIEW", ctx.getBean(ReviewService.class).status("R-0001"));
            int count = ctx.getBeanNamesForType(UnregisteredAspect.class).length;
            System.out.println("UnregisteredAspect beans: " + count);
            assertEquals(0, count);
        }
    }
}
