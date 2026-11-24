package com.example.permit.schedule.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 比較用：11/17 で ISO-8859-1 になった、日本語の文字列を返すメソッド（CharacterEncodingFilter で変わるかを見る）。 */
@RestController
public class LegacyCountController {

    @GetMapping("/legacy/count-ja")
    public String countJa() {
        return "件数=3";
    }

    /** 比較用：produces で charset を指定した場合。 */
    @GetMapping(path = "/legacy/count-ja-utf8", produces = "text/plain;charset=UTF-8")
    public String countJaUtf8() {
        return "件数=3";
    }
}
