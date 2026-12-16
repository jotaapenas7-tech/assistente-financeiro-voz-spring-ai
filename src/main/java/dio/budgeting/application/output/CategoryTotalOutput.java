package dio.budgeting.application.output;

/**
 * Total gasto em uma categoria.
 *
 * @param total valor em reais
 */
public record CategoryTotalOutput(String category, int transactionCount, double total) {
}
