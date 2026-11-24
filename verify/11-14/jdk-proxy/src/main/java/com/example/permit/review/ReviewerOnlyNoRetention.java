package com.example.permit.review;

import java.lang.annotation.ElementType;
import java.lang.annotation.Target;

/** 比較用：@Retention を書き忘れたアノテーション。 */
@Target(ElementType.METHOD)
public @interface ReviewerOnlyNoRetention {
}
