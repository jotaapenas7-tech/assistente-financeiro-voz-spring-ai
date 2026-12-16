package dio.budgeting.infrastructure.http.request;

import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Corpo do POST /transactions.
 *
 * @param amount valor em centavos (80 reais = 8000)
 */
public record TransactionRequest(
        @NotBlank(message = "informe a descrição do gasto")
        @Size(max = Transaction.MAX_DESCRIPTION_LENGTH, message = "a descrição deve ter no máximo 255 caracteres")
        String description,

        @NotNull(message = "informe a categoria")
        Category category,

        @Positive(message = "o valor deve ser maior que zero (em centavos)")
        long amount) {

    public PersistTransactionInput toInput() {
        return new PersistTransactionInput(description, amount, category);
    }
}
