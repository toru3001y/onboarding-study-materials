package com.example.permit.schedule;

/** LIKE のパターンに入れる前に、入力の \ と % と _ の前に \ を付ける（SQL 側は ESCAPE '\'）。 */
public final class LikeEscape {

    private LikeEscape() {
    }

    public static String escape(String input) {
        StringBuilder sb = new StringBuilder(input.length() + 8);
        for (char c : input.toCharArray()) {
            if (c == '\\' || c == '%' || c == '_') {
                sb.append('\\');
            }
            sb.append(c);
        }
        return sb.toString();
    }
}
