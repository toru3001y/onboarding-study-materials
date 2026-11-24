package com.example.permit.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.StringWriter;
import java.lang.reflect.Method;
import java.net.URI;
import java.util.List;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

import org.junit.jupiter.api.Test;

class AnnotationTest {

    @Test
    void RUNTIMEのアノテーションはリフレクションで読める() throws Exception {
        Method approve = ReviewService.class.getMethod("approve", String.class);
        ReviewerOnly rule = approve.getAnnotation(ReviewerOnly.class);
        assertNotNull(rule);
        assertEquals("承認", rule.value());
        System.out.println("approve on interface: " + rule);
    }

    @Test
    void Retentionを書き忘れると実行時には読めない() throws Exception {
        Method status = ReviewServiceImpl.class.getMethod("status", String.class);
        assertNull(status.getAnnotation(ReviewerOnlyNoRetention.class));
        assertEquals(0, status.getAnnotations().length);
        System.out.println("status annotations at run time: " + List.of(status.getAnnotations()));
    }

    @Test
    void インターフェースのメソッドの注釈は実装クラスのメソッドからは見えない() throws Exception {
        Method onInterface = ReviewService.class.getMethod("approve", String.class);
        Method onImpl = ReviewServiceImpl.class.getMethod("approve", String.class);
        assertTrue(onInterface.isAnnotationPresent(ReviewerOnly.class));
        assertFalse(onImpl.isAnnotationPresent(ReviewerOnly.class));
    }

    @Test
    void 実装クラスのメソッドの注釈はインターフェースのメソッドからは見えない() throws Exception {
        Method onInterface = ReviewService.class.getMethod("reject", String.class);
        Method onImpl = ReviewServiceImpl.class.getMethod("reject", String.class);
        assertFalse(onInterface.isAnnotationPresent(ReviewerOnly.class));
        assertTrue(onImpl.isAnnotationPresent(ReviewerOnly.class));
    }

    @Test
    void Targetに合わない場所に付けるとコンパイルエラー() {
        String source = String.join("\n",
                "import com.example.permit.review.ReviewerOnly;",
                "class FieldUse {",
                "    @ReviewerOnly",
                "    String receiptNo;",
                "}");
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        JavaFileObject file = new SimpleJavaFileObject(URI.create("string:///FieldUse.java"),
                JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return source;
            }
        };
        List<String> options = List.of("-classpath", System.getProperty("java.class.path"),
                "-d", "target/javac-out");
        boolean ok = compiler.getTask(new StringWriter(), null, diagnostics, options, null, List.of(file)).call();

        assertFalse(ok);
        for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) {
            System.out.println("javac: " + d.getKind() + " line " + d.getLineNumber() + ": "
                    + d.getMessage(java.util.Locale.ENGLISH));
        }
    }
}
