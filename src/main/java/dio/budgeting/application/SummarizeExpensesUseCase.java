package dio.budgeting.application;

import dio.budgeting.application.output.CategoryTotalOutput;
import dio.budgeting.application.output.ExpenseSummaryOutput;
import dio.budgeting.application.output.Reais;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Nova consulta financeira: quanto foi gasto no total e em cada categoria.
 * Fica disponível tanto para a API REST quanto para a IA (Tool Calling).
 */
@Service
public class SummarizeExpensesUseCase {
    private final TransactionRepository transactionRepository;

    public SummarizeExpensesUseCase(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Tool(name = "summarize-expenses",
            description = "Resume os gastos registrados: valor total em reais, quantidade de transações "
                    + "e total por categoria, do maior para o menor. Use quando o usuário perguntar quanto "
                    + "gastou no total, em qual categoria gastou mais ou pedir um resumo dos gastos.")
    public ExpenseSummaryOutput execute() {
        List<Transaction> transactions = transactionRepository.findAll();

        Map<Category, CategoryAccumulator> totals = new EnumMap<>(Category.class);
        for (Transaction transaction : transactions) {
            totals.computeIfAbsent(transaction.getCategory(), category -> new CategoryAccumulator())
                    .add(transaction.getAmount());
        }

        List<CategoryTotalOutput> categories = totals.entrySet().stream()
                .sorted(Comparator
                        .comparingLong((Map.Entry<Category, CategoryAccumulator> entry) -> entry.getValue().cents)
                        .reversed()
                        .thenComparing(entry -> entry.getKey().name()))
                .map(entry -> new CategoryTotalOutput(
                        entry.getKey().name(),
                        entry.getValue().count,
                        Reais.fromCents(entry.getValue().cents)))
                .toList();

        long totalCents = transactions.stream().mapToLong(Transaction::getAmount).sum();
        return new ExpenseSummaryOutput(transactions.size(), Reais.fromCents(totalCents), categories);
    }

    private static final class CategoryAccumulator {
        private long cents;
        private int count;

        private void add(long amountInCents) {
            cents += amountInCents;
            count++;
        }
    }
}
