package dio.budgeting.infrastructure.http;

import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.SummarizeExpensesUseCase;
import dio.budgeting.domain.Category;
import dio.budgeting.infrastructure.ai.BudgetAssistant;
import dio.budgeting.infrastructure.http.request.AssistantTextRequest;
import dio.budgeting.infrastructure.http.request.TransactionRequest;
import dio.budgeting.infrastructure.http.response.AssistantTextResponse;
import dio.budgeting.infrastructure.http.response.ExpenseSummaryResponse;
import dio.budgeting.infrastructure.http.response.TransactionResponse;
import jakarta.validation.Valid;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/transactions")
public class TransactionController {
    static final MediaType AUDIO_MPEG = MediaType.parseMediaType("audio/mpeg");

    private final PersistTransactionUseCase persistTransactionUseCase;
    private final ListTransactionsByCategoryUseCase listTransactionsByCategoryUseCase;
    private final SummarizeExpensesUseCase summarizeExpensesUseCase;
    private final BudgetAssistant budgetAssistant;

    public TransactionController(PersistTransactionUseCase persistTransactionUseCase,
                                 ListTransactionsByCategoryUseCase listTransactionsByCategoryUseCase,
                                 SummarizeExpensesUseCase summarizeExpensesUseCase,
                                 BudgetAssistant budgetAssistant) {
        this.persistTransactionUseCase = persistTransactionUseCase;
        this.listTransactionsByCategoryUseCase = listTransactionsByCategoryUseCase;
        this.summarizeExpensesUseCase = summarizeExpensesUseCase;
        this.budgetAssistant = budgetAssistant;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse createTransaction(@Valid @RequestBody TransactionRequest request) {
        var transaction = persistTransactionUseCase.execute(request.toInput());
        return TransactionResponse.from(transaction);
    }

    @GetMapping("/summary")
    public ExpenseSummaryResponse summarizeExpenses() {
        return ExpenseSummaryResponse.from(summarizeExpensesUseCase.execute());
    }

    @GetMapping("/{category}")
    public List<TransactionResponse> readTransactions(@PathVariable Category category) {
        return listTransactionsByCategoryUseCase.execute(category).stream().map(TransactionResponse::from).toList();
    }

    /** Mesmo fluxo da IA, mas em texto: útil para testar sem gravar áudio e sem gastar com voz. */
    @PostMapping(value = "/ai/text", consumes = MediaType.APPLICATION_JSON_VALUE)
    public AssistantTextResponse askAssistant(@Valid @RequestBody AssistantTextRequest request) {
        return new AssistantTextResponse(budgetAssistant.answer(request.message()));
    }

    /** Fluxo principal: áudio -> texto -> IA com ferramentas -> resposta em áudio. */
    @PostMapping(value = "/ai", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Resource> transcribe(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Envie um arquivo de áudio com conteúdo no campo 'file'");
        }

        var userMessage = budgetAssistant.transcribe(file.getResource());
        var answer = budgetAssistant.answer(userMessage);
        var audio = new ByteArrayResource(budgetAssistant.speak(answer));

        return ResponseEntity.ok()
                .contentType(AUDIO_MPEG)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("audio.mp3")
                                .build()
                                .toString())
                .body(audio);
    }
}
