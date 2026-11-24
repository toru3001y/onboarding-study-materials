package com.example.permit.review.v5;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;

import javax.validation.Validation;
import javax.validation.Validator;
import javax.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.example.permit.schedule.ReviewKind;

/**
 * 観点5のダメな例（-Pjakarta-mix で動かす）：フォームに jakarta.validation の注釈を付け、
 * コンパイルを通すために jakarta.validation-api 3.0.2 を足してしまった。
 * 動いている Hibernate Validator 6.2.3 は javax.validation の実装なので、この注釈を見ない。
 */
class JakartaFormTest {

    static class Form {
        @jakarta.validation.constraints.NotNull
        LocalDate reviewDate;
        @jakarta.validation.constraints.NotNull
        ReviewKind kind;

        Form(LocalDate reviewDate, ReviewKind kind) {
            this.reviewDate = reviewDate;
            this.kind = kind;
        }
    }

    static ValidatorFactory factory;
    static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    /** ダメな点：正しい入力しか確かめていないので、チェックが効いていないことに気づけない。 */
    @Test
    void 正しい入力は違反なし() {
        assertEquals(0, validator.validate(new Form(LocalDate.of(2027, 1, 4), ReviewKind.DOCUMENT)).size());
    }

    /** 直し方：違反になるはずの入力も確かめる。javax の注釈（JavaxFormTest）では 1件になる。 */
    @Test
    void 種類が空なら違反1件() {
        assertEquals(1, validator.validate(new Form(LocalDate.of(2027, 1, 4), null)).size());
    }
}
