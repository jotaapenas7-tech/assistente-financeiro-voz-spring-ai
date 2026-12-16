package dio.budgeting.application;

import dio.budgeting.InMemoryTransactionRepository;
import dio.budgeting.application.output.CategoryTotalOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SummarizeExpensesUseCaseTest {
    private InMemoryTransactionRepository repository;
    private SummarizeExpensesUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryTransactionRepository();
        useCase = new SummarizeExpensesUseCase(repository);
    }

    @Test
    void should_returnZero_when_thereAreNoTransactions() {
        var summary = useCase.execute();

        assertThat(summary.transactionCount()).isZero();
        assertThat(summary.total()).isZero();
        assertThat(summary.categories()).isEmpty();
    }

    @Test
    void should_sumByCategoryFromHighestToLowest_when_thereAreTransactions() {
        repository.save(new Transaction("Mercado do mês", 8000, Category.GROCERIES));
        repository.save(new Transaction("Padaria", 4550, Category.GROCERIES));
        repository.save(new Transaction("Gasolina", 12000, Category.AUTO));
        repository.save(new Transaction("Remédio", 2500, Category.PHARMA));

        var summary = useCase.execute();

        assertThat(summary.transactionCount()).isEqualTo(4);
        assertThat(summary.total()).isEqualTo(270.5);
        assertThat(summary.categories()).containsExactly(
                new CategoryTotalOutput("GROCERIES", 2, 125.5),
                new CategoryTotalOutput("AUTO", 1, 120.0),
                new CategoryTotalOutput("PHARMA", 1, 25.0));
    }

    @Test
    void should_orderByName_when_categoriesHaveSameTotal() {
        repository.save(new Transaction("Lanche", 3000, Category.RESTAURANT));
        repository.save(new Transaction("Estacionamento", 3000, Category.AUTO));

        var summary = useCase.execute();

        assertThat(summary.categories())
                .extracting(CategoryTotalOutput::category)
                .containsExactly("AUTO", "RESTAURANT");
    }
}
