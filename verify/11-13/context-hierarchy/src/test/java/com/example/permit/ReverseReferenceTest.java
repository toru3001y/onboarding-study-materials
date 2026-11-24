package com.example.permit;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.UnsatisfiedDependencyException;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;

import com.example.permit.config.RootConfig;

/** Root の Bean が Servlet Context の Controller を参照しようとすると、Root の起動で失敗する。 */
class ReverseReferenceTest {

    @Test
    void RootからControllerは参照できない() {
        var root = new AnnotationConfigWebApplicationContext();
        root.setServletContext(new MockServletContext());
        root.getEnvironment().setActiveProfiles("reverse");
        root.register(RootConfig.class);

        var ex = assertThrows(UnsatisfiedDependencyException.class, root::refresh);
        System.out.println("===== reverse =====");
        System.out.println(ex);
        for (Throwable c = ex.getCause(); c != null; c = c.getCause()) {
            System.out.println("Caused by: " + c);
        }
        System.out.println("===== end reverse =====");
        assertInstanceOf(NoSuchBeanDefinitionException.class, ex.getCause());
    }
}
