package com.example.permit.notice;

/** 非ASCII文字を \\uXXXX で表す（ログの文字コードに左右されずに中身を確かめるため）。 */
final class Escape {

    private Escape() {
    }

    static String of(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c < 0x80) {
                sb.append(c);
            } else {
                sb.append(String.format("\\u%04X", (int) c));
            }
        }
        return sb.toString();
    }
}
