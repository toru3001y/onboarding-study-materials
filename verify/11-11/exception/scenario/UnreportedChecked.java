import com.example.loan.repository.LoanRepository;

/** checked 例外を catch も throws もしない（資料1節）。 */
class UnreportedChecked {
    String borrower(int loanId) {
        return new LoanRepository().findBorrower(loanId);
    }
}
