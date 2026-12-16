package dio.budgeting;

import dio.budgeting.application.SummarizeExpensesUseCase;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sobe a aplicação inteira com banco H2 em memória e uma chave falsa da OpenAI
 * (nenhuma chamada à OpenAI é feita aqui).
 */
@SpringBootTest(properties = "spring.ai.openai.api-key=chave-falsa-para-testes")
class BudgetingApplicationTests {

    @Autowired
    TransactionRepository transactionRepository;

    @Autowired
    SummarizeExpensesUseCase summarizeExpensesUseCase;

    @Test
    void contextLoads() {
        assertThat(transactionRepository).isNotNull();
    }

    @Test
    void should_persistAndSummarizeTransactions_when_usingTheDatabase() {
        transactionRepository.save(new Transaction("Pedágio", 1890, Category.AUTO));
        transactionRepository.save(new Transaction("Jantar", 9900, Category.RESTAURANT));

        assertThat(transactionRepository.findAllByCategory(Category.AUTO))
                .extracting(Transaction::getDescription)
                .contains("Pedágio");

        var summary = summarizeExpensesUseCase.execute();
        assertThat(summary.transactionCount()).isGreaterThanOrEqualTo(2);
        assertThat(summary.total()).isGreaterThanOrEqualTo(117.9);
    }
}
