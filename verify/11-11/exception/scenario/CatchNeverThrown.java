import java.sql.SQLException;

/** try の中で投げられない checked 例外を catch する（資料1節）。 */
class CatchNeverThrown {
    int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (SQLException e) {
            return -1;
        }
    }
}
