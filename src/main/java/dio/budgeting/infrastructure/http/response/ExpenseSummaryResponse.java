package dio.budgeting.infrastructure.http.response;

import dio.budgeting.application.output.CategoryTotalOutput;
import dio.budgeting.application.output.ExpenseSummaryOutput;

import java.util.List;

/** Resposta do GET /transactions/summary. Valores em reais. */
public record ExpenseSummaryResponse(int transactionCount, double total, List<CategoryTotal> categories) {

    public record CategoryTotal(String category, int transactionCount, double total) {
        static CategoryTotal from(CategoryTotalOutput output) {
            return new CategoryTotal(output.category(), output.transactionCount(), output.total());
        }
    }

    public static ExpenseSummaryResponse from(ExpenseSummaryOutput output) {
        return new ExpenseSummaryResponse(
                output.transactionCount(),
                output.total(),
                output.categories().stream().map(CategoryTotal::from).toList());
    }
}
