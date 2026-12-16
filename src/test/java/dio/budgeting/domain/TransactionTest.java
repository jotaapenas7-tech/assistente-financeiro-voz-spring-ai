package dio.budgeting.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransactionTest {

    @Test
    void should_createTransaction_when_dataIsValid() {
        var transaction = new Transaction("  Compras no mercado  ", 8000, Category.GROCERIES);

        assertThat(transaction.getId()).isNotNull();
        assertThat(transaction.getDescription()).isEqualTo("Compras no mercado");
        assertThat(transaction.getAmount()).isEqualTo(8000);
        assertThat(transaction.getCategory()).isEqualTo(Category.GROCERIES);
    }

    @Test
    void should_rejectTransaction_when_descriptionIsBlank() {
        assertThatThrownBy(() -> new Transaction("   ", 8000, Category.GROCERIES))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("descrição");
    }

    @Test
    void should_rejectTransaction_when_descriptionIsTooLong() {
        var description = "a".repeat(Transaction.MAX_DESCRIPTION_LENGTH + 1);

        assertThatThrownBy(() -> new Transaction(description, 8000, Category.GROCERIES))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void should_rejectTransaction_when_amountIsNotPositive() {
        assertThatThrownBy(() -> new Transaction("Farmácia", 0, Category.PHARMA))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maior que zero");
        assertThatThrownBy(() -> new Transaction("Farmácia", -500, Category.PHARMA))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void should_rejectTransaction_when_categoryIsMissing() {
        assertThatThrownBy(() -> new Transaction("Farmácia", 2500, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("categoria");
    }
}
