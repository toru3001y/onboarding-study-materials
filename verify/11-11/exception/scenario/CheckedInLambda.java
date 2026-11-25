import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;

import com.example.loan.repository.LoanRepository;

/** ストリームのラムダの中で checked 例外を投げるメソッドを呼ぶ。外側のメソッドに throws があっても通らない（資料1節）。 */
class CheckedInLambda {
    List<String> borrowers(List<Integer> ids) throws SQLException {
        LoanRepository repository = new LoanRepository();
        return ids.stream().map(id -> repository.findBorrower(id)).collect(Collectors.toList());
    }
}
