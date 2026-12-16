package dio.budgeting.infrastructure.ai;

import org.springframework.core.io.Resource;

/**
 * Assistente financeiro com IA. Junta as três capacidades usadas no fluxo por voz:
 * transcrever o áudio, interpretar o pedido (com Tool Calling) e gerar a resposta falada.
 *
 * <p>Ter uma interface aqui separa o controller dos detalhes do Spring AI e permite
 * testar os endpoints sem chamar a OpenAI.</p>
 */
public interface BudgetAssistant {

    /** Transforma o áudio enviado pelo cliente em texto. */
    String transcribe(Resource audio);

    /** Interpreta o pedido em texto, executa as ferramentas necessárias e devolve a resposta. */
    String answer(String message);

    /** Converte a resposta em áudio MP3. */
    byte[] speak(String text);
}
