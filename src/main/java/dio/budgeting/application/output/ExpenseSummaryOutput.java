package dio.budgeting.application.output;

import java.util.List;

/**
 * Resumo dos gastos registrados.
 *
 * @param total      soma de todos os gastos, em reais
 * @param categories totais por categoria, do maior para o menor
 */
public record ExpenseSummaryOutput(int transactionCount, double total, List<CategoryTotalOutput> categories) {
}
