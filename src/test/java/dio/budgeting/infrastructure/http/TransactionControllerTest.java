package dio.budgeting.infrastructure.http;

import dio.budgeting.InMemoryTransactionRepository;
import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.SummarizeExpensesUseCase;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.infrastructure.ai.BudgetAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa os endpoints com os casos de uso de verdade, um repositório em memória
 * e um assistente falso, para não depender da OpenAI.
 */
class TransactionControllerTest {
    private InMemoryTransactionRepository repository;
    private FakeBudgetAssistant assistant;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        repository = new InMemoryTransactionRepository();
        assistant = new FakeBudgetAssistant();
        var controller = new TransactionController(
                new PersistTransactionUseCase(repository),
                new ListTransactionsByCategoryUseCase(repository),
                new SummarizeExpensesUseCase(repository),
                assistant);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void should_createTransactionAndAnswerInReais_when_requestIsValid() throws Exception {
        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description": "Compras no mercado", "category": "GROCERIES", "amount": 8000}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value("Compras no mercado"))
                .andExpect(jsonPath("$.category").value("GROCERIES"))
                .andExpect(jsonPath("$.amount").value(80.0));

        assertThat(repository.findAll()).hasSize(1);
    }

    @Test
    void should_returnBadRequest_when_transactionIsInvalid() throws Exception {
        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description": "  ", "category": "GROCERIES", "amount": 0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Requisição inválida"));

        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    void should_listOnlyTheRequestedCategory() throws Exception {
        repository.save(new Transaction("Mercado", 8000, Category.GROCERIES));
        repository.save(new Transaction("Farmácia", 2500, Category.PHARMA));

        mockMvc.perform(get("/transactions/PHARMA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].description").value("Farmácia"))
                .andExpect(jsonPath("$[0].amount").value(25.0));
    }

    @Test
    void should_returnSummaryByCategory() throws Exception {
        repository.save(new Transaction("Mercado", 8000, Category.GROCERIES));
        repository.save(new Transaction("Padaria", 1250, Category.GROCERIES));
        repository.save(new Transaction("Gasolina", 15000, Category.AUTO));

        mockMvc.perform(get("/transactions/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionCount").value(3))
                .andExpect(jsonPath("$.total").value(242.5))
                .andExpect(jsonPath("$.categories[0].category").value("AUTO"))
                .andExpect(jsonPath("$.categories[0].total").value(150.0))
                .andExpect(jsonPath("$.categories[1].category").value("GROCERIES"))
                .andExpect(jsonPath("$.categories[1].transactionCount").value(2));
    }

    @Test
    void should_answerTextMessage_when_askingTheAssistant() throws Exception {
        assistant.answer = "Registrei 80 reais no mercado.";

        mockMvc.perform(post("/transactions/ai/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message": "Gastei 80 reais no mercado"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Registrei 80 reais no mercado."));

        assertThat(assistant.messages).containsExactly("Gastei 80 reais no mercado");
    }

    @Test
    void should_returnBadRequest_when_textMessageIsBlank() throws Exception {
        mockMvc.perform(post("/transactions/ai/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message": ""}
                                """))
                .andExpect(status().isBadRequest());

        assertThat(assistant.messages).isEmpty();
    }

    @Test
    void should_transcribeAnswerAndSpeak_when_audioIsSent() throws Exception {
        assistant.transcription = "Gastei 40 reais na farmácia";
        assistant.answer = "Registrei 40 reais na farmácia.";
        var audio = new MockMultipartFile("file", "gasto.m4a", "audio/mp4", new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/transactions/ai").file(audio))
                .andExpect(status().isOk())
                .andExpect(content().contentType("audio/mpeg"))
                .andExpect(header().string("Content-Disposition", containsString("audio.mp3")))
                .andExpect(content().bytes("Registrei 40 reais na farmácia.".getBytes(StandardCharsets.UTF_8)));

        assertThat(assistant.receivedAudio).isEqualTo(new byte[]{1, 2, 3});
        assertThat(assistant.messages).containsExactly("Gastei 40 reais na farmácia");
    }

    @Test
    void should_returnBadRequest_when_audioIsEmpty() throws Exception {
        var emptyAudio = new MockMultipartFile("file", "vazio.m4a", "audio/mp4", new byte[0]);

        mockMvc.perform(multipart("/transactions/ai").file(emptyAudio))
                .andExpect(status().isBadRequest());

        assertThat(assistant.messages).isEmpty();
    }

    /** Assistente falso: devolve respostas fixas e guarda o que recebeu. */
    static class FakeBudgetAssistant implements BudgetAssistant {
        String transcription = "";
        String answer = "";
        byte[] receivedAudio;
        final List<String> messages = new ArrayList<>();

        @Override
        public String transcribe(Resource audio) {
            try {
                receivedAudio = audio.getContentAsByteArray();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return transcription;
        }

        @Override
        public String answer(String message) {
            messages.add(message);
            return answer;
        }

        @Override
        public byte[] speak(String text) {
            // Em vez de áudio de verdade, devolve o próprio texto em bytes.
            return text.getBytes(StandardCharsets.UTF_8);
        }
    }
}
