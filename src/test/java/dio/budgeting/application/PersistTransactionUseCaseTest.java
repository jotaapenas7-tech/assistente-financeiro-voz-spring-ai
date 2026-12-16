package dio.budgeting.application;

import dio.budgeting.InMemoryTransactionRepository;
import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.domain.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PersistTransactionUseCaseTest {
    private InMemoryTransactionRepository repository;
    private PersistTransactionUseCase useCase;

    @BeforeEach
    void setUp() {
        repository = new InMemoryTransactionRepository();
        useCase = new PersistTransactionUseCase(repository);
    }

    @Test
    void should_saveTransactionAndReturnValueInReais_when_inputIsValid() {
        var output = useCase.execute(new PersistTransactionInput("Almoço no restaurante", 4590, Category.RESTAURANT));

        assertThat(output.value()).isEqualTo(45.9);
        assertThat(output.category()).isEqualTo("RESTAURANT");
        assertThat(repository.findAll()).hasSize(1);
    }

    @Test
    void should_notSaveAnything_when_inputIsInvalid() {
        assertThatThrownBy(() -> useCase.execute(new PersistTransactionInput("Posto", 0, Category.AUTO)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(repository.findAll()).isEmpty();
    }
}
