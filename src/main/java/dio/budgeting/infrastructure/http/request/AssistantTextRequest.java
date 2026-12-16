package dio.budgeting.infrastructure.http.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Corpo do POST /transactions/ai/text: o mesmo pedido que seria falado, só que em texto. */
public record AssistantTextRequest(
        @NotBlank(message = "informe a mensagem para o assistente")
        @Size(max = 1000, message = "a mensagem deve ter no máximo 1000 caracteres")
        String message) {
}
