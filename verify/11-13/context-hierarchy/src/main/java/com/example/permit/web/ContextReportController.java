package com.example.permit.web;

import java.util.Arrays;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.permit.service.ReceiptNumberService;

/** 自分が属するコンテキストと、その親の中身を返す（実測用）。 */
@RestController
public class ContextReportController {

    private final ReceiptNumberService receiptNumberService;
    private final ApplicationContext context; // このControllerが属するコンテキスト

    public ContextReportController(ReceiptNumberService receiptNumberService, ApplicationContext context) {
        this.receiptNumberService = receiptNumberService;
        this.context = context;
    }

    @GetMapping("/contexts")
    public String report() {
        ApplicationContext root = context.getParent();
        StringBuilder sb = new StringBuilder();
        sb.append("servlet context : ").append(context.getDisplayName()).append('\n');
        sb.append("parent          : ").append(root == null ? "null" : root.getDisplayName()).append('\n');
        sb.append("root beans      : ").append(appBeans(root)).append('\n');
        sb.append("servlet beans   : ").append(appBeans(context)).append('\n');
        sb.append("injected service: ").append(id(receiptNumberService)).append('\n');
        sb.append("root's service  : ").append(id(root.getBean(ReceiptNumberService.class))).append('\n');
        sb.append("same instance   : ")
                .append(receiptNumberService == root.getBean(ReceiptNumberService.class)).append('\n');
        sb.append("next number     : ").append(receiptNumberService.next()).append('\n');
        return sb.toString();
    }

    /** getBeanDefinitionNames は親コンテキストを見ない。com.example のクラスの Bean だけを並べる。 */
    private static String appBeans(ApplicationContext ctx) {
        return Arrays.stream(ctx.getBeanDefinitionNames())
                .filter(name -> {
                    Class<?> type = ctx.getType(name);
                    return type != null && type.getName().startsWith("com.example");
                })
                .sorted()
                .collect(Collectors.joining(", ", "[", "]"))
                + " (all definitions: " + ctx.getBeanDefinitionCount() + ")";
    }

    private static String id(Object bean) {
        return bean.getClass().getSimpleName() + "@" + Integer.toHexString(System.identityHashCode(bean));
    }
}
