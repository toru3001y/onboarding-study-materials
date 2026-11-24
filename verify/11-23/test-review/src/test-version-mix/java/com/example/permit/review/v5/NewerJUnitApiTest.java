package com.example.permit.review.v5;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

/** 観点5のダメな例（-Pversion-mix で動かす）：JUnit 5.11 で入った @FieldSource。5.10.2 にはない。 */
class NewerJUnitApiTest {

    static final List<Integer> DAYS = List.of(1, 60);

    @ParameterizedTest
    @FieldSource("DAYS")
    void 範囲内(int days) {
        assertTrue(days >= 1 && days <= 60);
    }
}
