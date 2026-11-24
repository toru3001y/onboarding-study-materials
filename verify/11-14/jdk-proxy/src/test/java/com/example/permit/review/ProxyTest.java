package com.example.permit.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.lang.reflect.UndeclaredThrowableException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class ProxyTest {

    private final List<String> calls = new ArrayList<>();

    private ReviewService proxy(String role, boolean lookAtTargetMethod) {
        return (ReviewService) Proxy.newProxyInstance(
                ReviewService.class.getClassLoader(),
                new Class<?>[] { ReviewService.class },
                new ReviewerOnlyHandler(new ReviewServiceImpl(), role, lookAtTargetMethod, calls));
    }

    @Test
    void プロキシのクラスを調べる() {
        ReviewService service = proxy("REVIEWER", false);
        Class<?> c = service.getClass();
        System.out.println("proxy class: " + c.getName() + ", superclass: " + c.getSuperclass().getName()
                + ", interfaces: " + Arrays.toString(c.getInterfaces())
                + ", isProxyClass: " + Proxy.isProxyClass(c)
                + ", handler: " + Proxy.getInvocationHandler(service).getClass().getSimpleName());
        assertTrue(Proxy.isProxyClass(c));
        assertEquals(Proxy.class, c.getSuperclass());
    }

    @Test
    void 審査担当者なら承認できる() {
        assertEquals("R-0001:APPROVED", proxy("REVIEWER", false).approve("R-0001"));
        assertEquals(List.of("ReviewService#approve"), calls);
    }

    @Test
    void 申請者は承認できない() {
        var ex = assertThrows(SecurityException.class, () -> proxy("APPLICANT", false).approve("R-0001"));
        System.out.println("approve as APPLICANT: " + ex);
    }

    @Test
    void 実装クラスにだけ付けた注釈はinvokeのMethodからは見えず_素通りする() {
        // reject の @ReviewerOnly は ReviewServiceImpl 側にだけある
        assertEquals("R-0001:REJECTED", proxy("APPLICANT", false).reject("R-0001"));
        System.out.println("reject as APPLICANT (interface method only): passed through, calls=" + calls);
    }

    @Test
    void 実装クラスのメソッドも見れば止められる() {
        var ex = assertThrows(SecurityException.class, () -> proxy("APPLICANT", true).reject("R-0001"));
        System.out.println("reject as APPLICANT (look at target method): " + ex);
    }

    @Test
    void toStringもハンドラに来る() {
        ReviewService service = proxy("REVIEWER", false);
        String s = service.toString();
        service.hashCode();
        System.out.println("toString(): " + s + ", calls=" + calls);
        assertEquals(List.of("Object#toString", "Object#hashCode"), calls);
    }

    @Test
    void 自分自身のメソッド呼び出しはプロキシを通らない() {
        // approveAll には @ReviewerOnly がない。中で this.approve(...) を呼ぶ
        List<String> results = proxy("APPLICANT", false).approveAll(List.of("R-0001", "R-0002"));
        System.out.println("approveAll as APPLICANT: " + results + ", calls=" + calls);
        assertEquals(List.of("R-0001:APPROVED", "R-0002:APPROVED"), results);
        assertEquals(List.of("ReviewService#approveAll"), calls);
    }

    @Test
    void 本物が投げた例外はハンドラで外せばそのまま届く() {
        var ex = assertThrows(IllegalArgumentException.class, () -> proxy("REVIEWER", false).status("X-1"));
        System.out.println("status via ReviewerOnlyHandler: " + ex);
    }

    @Test
    void InvocationTargetExceptionをそのまま投げるとUndeclaredThrowableExceptionになる() {
        ReviewService naive = (ReviewService) Proxy.newProxyInstance(
                ReviewService.class.getClassLoader(),
                new Class<?>[] { ReviewService.class },
                new NaiveHandler(new ReviewServiceImpl()));

        var ex = assertThrows(UndeclaredThrowableException.class, () -> naive.status("X-1"));
        System.out.println("===== naive =====");
        System.out.println(ex);
        for (Throwable c = ex.getCause(); c != null; c = c.getCause()) {
            System.out.println("Caused by: " + c);
        }
        System.out.println("===== end naive =====");
        var ite = assertInstanceOf(InvocationTargetException.class, ex.getCause());
        assertInstanceOf(IllegalArgumentException.class, ite.getCause());
    }

    @Test
    void インターフェースでないクラスを渡すとIllegalArgumentException() {
        var ex = assertThrows(IllegalArgumentException.class, () -> Proxy.newProxyInstance(
                NoticeWriter.class.getClassLoader(),
                new Class<?>[] { NoticeWriter.class },
                (p, m, a) -> null));
        System.out.println("class instead of interface: " + ex);
    }

    sealed interface NoticeChannel permits MailChannel {
    }

    static final class MailChannel implements NoticeChannel {
    }

    @Test
    void sealedなインターフェースにはプロキシを作れない() {
        var ex = assertThrows(IllegalArgumentException.class, () -> Proxy.newProxyInstance(
                NoticeChannel.class.getClassLoader(),
                new Class<?>[] { NoticeChannel.class },
                (p, m, a) -> null));
        System.out.println("sealed interface: " + ex);
    }

    @Test
    void プロキシを実装クラスにキャストするとClassCastException() {
        Object service = proxy("REVIEWER", false);
        var ex = assertThrows(ClassCastException.class, () -> {
            ReviewServiceImpl impl = (ReviewServiceImpl) service;
            impl.approve("R-0001");
        });
        System.out.println("cast to impl: " + ex);
    }
}
