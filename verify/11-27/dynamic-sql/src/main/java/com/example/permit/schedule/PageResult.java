package com.example.permit.schedule;

import java.util.List;

/** 1ページ分の結果と総件数。 */
public record PageResult<T>(List<T> items, long total, int page, int size) {

    public int totalPages() {
        return (int) ((total + size - 1) / size);
    }
}
