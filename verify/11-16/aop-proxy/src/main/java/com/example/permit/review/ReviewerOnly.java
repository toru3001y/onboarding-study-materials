package com.example.permit.review;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 審査担当者（REVIEWER）だけが呼べるメソッドに付ける（11/14 と同じ）。 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ReviewerOnly {

    /** 拒否したときのメッセージに使う、操作の名前。 */
    String value() default "";
}
