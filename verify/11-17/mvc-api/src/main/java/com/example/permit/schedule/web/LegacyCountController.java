package com.example.permit.schedule.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/** 比較用：@RestController ではなく @Controller。 */
@Controller
@RequestMapping("/legacy")
public class LegacyCountController {

    /** @ResponseBody を付け忘れた。戻り値の文字列はビュー名として扱われる。 */
    @GetMapping("/count")
    public String count() {
        return "count=3";
    }

    @GetMapping("/count-body")
    @ResponseBody
    public String countBody() {
        return "count=3";
    }

    /** 日本語を含む文字列を @ResponseBody で返す。 */
    @GetMapping("/count-ja")
    @ResponseBody
    public String countJa() {
        return "件数=3";
    }
}
