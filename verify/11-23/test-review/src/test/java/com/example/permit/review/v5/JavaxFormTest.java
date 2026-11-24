package com.example.permit.review.v5;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.Set;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;
import javax.validation.ValidatorFactory;
import javax.validation.constraints.NotNull;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.example.permit.schedule.ReviewKind;

/** 観点5の比較用：javax の注釈なら、Hibernate Validator 6.2.3 が確かめる。 */
class JavaxFormTest {

    static class Form {
        @NotNull
        LocalDate reviewDate;
        @NotNull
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

    @Test
    void 正しい入力は違反なし() {
        assertEquals(0, validator.validate(new Form(LocalDate.of(2027, 1, 4), ReviewKind.DOCUMENT)).size());
    }

    @Test
    void 種類が空なら違反1件() {
        Set<ConstraintViolation<Form>> violations = validator.validate(new Form(LocalDate.of(2027, 1, 4), null));
        assertEquals(1, violations.size());
    }
}
