package dio.budgeting.application.output;

import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionOutputTest {

    @Test
    void should_convertCentsToReais_when_mappingTransaction() {
        var output = TransactionOutput.from(new Transaction("Mercado", 8000, Category.GROCERIES));

        assertThat(output.value()).isEqualTo(80.0);
        assertThat(output.category()).isEqualTo("GROCERIES");
        assertThat(output.description()).isEqualTo("Mercado");
    }

    @Test
    void should_keepCents_when_valueHasDecimals() {
        assertThat(Reais.fromCents(1250)).isEqualTo(12.5);
        assertThat(Reais.fromCents(1)).isEqualTo(0.01);
        assertThat(Reais.fromCents(19990)).isEqualTo(199.9);
    }
}
