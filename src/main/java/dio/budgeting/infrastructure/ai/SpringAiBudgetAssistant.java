package dio.budgeting.infrastructure.ai;

import dio.budgeting.application.ListTransactionsByCategoryUseCase;
import dio.budgeting.application.PersistTransactionUseCase;
import dio.budgeting.application.SummarizeExpensesUseCase;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Implementação do assistente com Spring AI (OpenAI).
 * Antes, essa montagem ficava dentro do controller; agora o controller só cuida do HTTP.
 */
@Component
public class SpringAiBudgetAssistant implements BudgetAssistant {
    private final TranscriptionModel transcriptionModel;
    private final ChatClient chatClient;
    private final TextToSpeechModel textToSpeechModel;

    public SpringAiBudgetAssistant(TranscriptionModel transcriptionModel,
                                   ChatClient.Builder chatClientBuilder,
                                   TextToSpeechModel textToSpeechModel,
                                   @Value("classpath:prompts/system-message.st") Resource systemPrompt,
                                   PersistTransactionUseCase persistTransactionUseCase,
                                   ListTransactionsByCategoryUseCase listTransactionsByCategoryUseCase,
                                   SummarizeExpensesUseCase summarizeExpensesUseCase) throws IOException {
        this.transcriptionModel = transcriptionModel;
        this.textToSpeechModel = textToSpeechModel;
        this.chatClient = chatClientBuilder
                .defaultSystem(systemPrompt.getContentAsString(StandardCharsets.UTF_8))
                .defaultTools(persistTransactionUseCase, listTransactionsByCategoryUseCase, summarizeExpensesUseCase)
                .build();
    }

    @Override
    public String transcribe(Resource audio) {
        return transcriptionModel.transcribe(audio);
    }

    @Override
    public String answer(String message) {
        return chatClient.prompt().user(message).call().content();
    }

    @Override
    public byte[] speak(String text) {
        return textToSpeechModel.call(text);
    }
}
