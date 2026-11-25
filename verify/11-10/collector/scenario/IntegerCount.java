import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.example.loan.Loan;

/** counting() の結果を Map<String, Integer> で受けると、コンパイルが通るか（資料2節）。run.sh で javac にかける。 */
class IntegerCount {
    Map<String, Integer> byDept(List<Loan> loans) {
        return loans.stream().collect(Collectors.groupingBy(Loan::dept, Collectors.counting()));
    }
}
