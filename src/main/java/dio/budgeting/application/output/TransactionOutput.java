package dio.budgeting.application.output;

import dio.budgeting.domain.Transaction;

/**
 * Transação devolvida pelos casos de uso.
 *
 * @param value valor em reais. O domínio guarda o valor em centavos, então aqui ele é dividido por 100.
 */
public record TransactionOutput(String id, String description, String category, double value) {
    public static TransactionOutput from(Transaction transaction) {
        return new TransactionOutput(
                transaction.getId().uuid().toString(),
                transaction.getDescription(),
                transaction.getCategory().name(),
                Reais.fromCents(transaction.getAmount()));
    }
}
