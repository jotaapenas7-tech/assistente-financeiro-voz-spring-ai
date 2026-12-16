# Assistente financeiro por voz com Spring Boot e Spring AI

Projeto do desafio **"Desenvolvendo sua API Inteligente com Reconhecimento de Fala e Spring Boot"**, do bootcamp *Itaú - Java com Inteligência Artificial* da [DIO](https://www.dio.me).

Ele parte do projeto apresentado nas aulas (pasta [`05-spring-ai`](https://github.com/digitalinnovationone/dio-spring-boot-learning-track/tree/main/05-spring-ai) do repositório da trilha) e traz as melhorias descritas abaixo. O primeiro commit deste repositório é o projeto base sem alterações, então dá para ver exatamente o que mudou.

## O que o projeto faz

É uma API de orçamento pessoal que entende comandos de voz. Você grava algo como *"gastei 80 reais no mercado"* e a API:

1. recebe o arquivo de áudio;
2. transforma o áudio em texto (OpenAI Whisper);
3. usa um modelo de linguagem para entender a intenção do pedido;
4. executa uma função real da aplicação (Tool Calling): registrar um gasto, listar gastos de uma categoria ou resumir os gastos;
5. salva ou consulta as transações no banco de dados;
6. devolve a resposta em áudio (text-to-speech).

Também há endpoints REST comuns para cadastrar e consultar transações sem IA.

```mermaid
flowchart LR
    A[Áudio do cliente] --> B[Transcrição<br/>Whisper]
    B --> C[ChatClient<br/>gpt-4o-mini]
    C -- Tool Calling --> D[Casos de uso<br/>persist / list / summarize]
    D --> E[(MySQL)]
    C --> F[Resposta em texto]
    F --> G[Text-to-speech] --> H[Áudio MP3]
```

## Melhorias implementadas

| Melhoria | Por quê |
|---|---|
| **Correção da conversão de centavos para reais** | O valor é guardado em centavos, mas a resposta não dividia por 100: um gasto de 80 reais aparecia como `8000.0` e o assistente podia falar "8 mil reais". Agora a resposta traz `80.0`. |
| **Validações antes de salvar** | A transação só é criada com descrição preenchida (até 255 caracteres), valor maior que zero e categoria. A regra fica no domínio, então vale tanto para a API REST quanto para quando a IA chama a ferramenta. Na API, erros voltam como `400` com a lista de campos inválidos (formato ProblemDetail). |
| **Nova consulta: resumo de gastos** | Novo caso de uso `SummarizeExpensesUseCase`, disponível como ferramenta para a IA (`summarize-expenses`) e como endpoint `GET /transactions/summary`. Responde perguntas como *"quanto eu gastei no total?"* e *"em que categoria gastei mais?"*. |
| **Endpoint de texto para a IA** | `POST /transactions/ai/text` faz o mesmo fluxo da IA sem áudio. Facilita testar e depurar o assistente sem gravar voz e sem gastar com transcrição e síntese de fala. |
| **Mais categorias e prompt mais preciso** | Além de `GROCERIES`, `PHARMA` e `AUTO`, agora existem `RESTAURANT`, `SHOPPING` e `OTHER`. O prompt de sistema explica cada categoria, como converter reais para centavos, pede para não inventar valores e para responder em frases curtas (a resposta vira áudio). |
| **Assistente separado do controller** | A montagem do `ChatClient`, da transcrição e da voz saiu do controller e foi para `SpringAiBudgetAssistant`, atrás da interface `BudgetAssistant`. O controller passou a cuidar só do HTTP, e os endpoints puderam ser testados sem chamar a OpenAI. |
| **Testes que rodam sem OpenAI e sem Docker** | 22 testes de domínio, casos de uso, endpoints e um teste com a aplicação inteira usando H2 em memória. Os testes que chamam a OpenAI (do projeto base) continuam lá e só rodam quando a variável `OPENAI_API_KEY` existe. |
| **Build automático no GitHub** | O GitHub Actions compila e roda os testes a cada push. |

## Tecnologias

- Java 25
- Spring Boot 4 (Web, Validation, Data JPA, Docker Compose)
- Spring AI 2.0 com OpenAI: `ChatClient`, Tool Calling (`@Tool`), transcrição (`whisper-1`) e voz (`gpt-4o-mini-tts`)
- MySQL 9 via Docker Compose
- JUnit 5, AssertJ, MockMvc e H2 nos testes
- Gradle e GitHub Actions

## Como executar

Pré-requisitos: **Java 25**, **Docker** (para o MySQL) e uma **chave da API da OpenAI**.

```bash
# Linux / macOS
export OPENAI_API_KEY="sua_chave_aqui"
./gradlew bootRun
```

```powershell
# Windows (PowerShell)
$env:OPENAI_API_KEY="sua_chave_aqui"
.\gradlew.bat bootRun
```

Ao iniciar, o Spring Boot sobe o MySQL sozinho a partir do `compose.yml` (Docker precisa estar aberto). A API fica em `http://localhost:8080`.

Para rodar só os testes (não precisa de chave nem de Docker):

```bash
./gradlew test
```

## Como testar o fluxo principal

### 1. Pelo áudio (fluxo completo)

O projeto já tem gravações de exemplo em `src/test/resources/audio`.

```bash
curl -X POST http://localhost:8080/transactions/ai \
  -F "file=@src/test/resources/audio/recording-1.m4a" \
  --output resposta.mp3
```

Abra o `resposta.mp3` para ouvir a confirmação do assistente.

### 2. Pelo texto (mesmo fluxo, sem áudio)

```bash
curl -X POST http://localhost:8080/transactions/ai/text \
  -H "Content-Type: application/json" \
  -d '{"message": "Gastei 45 reais e 90 centavos almoçando no restaurante"}'
```

A resposta vem parecida com:

```json
{ "answer": "Registrei o almoço no restaurante de 45 reais e 90 centavos na categoria restaurante." }
```

Depois pergunte pelo resumo:

```bash
curl -X POST http://localhost:8080/transactions/ai/text \
  -H "Content-Type: application/json" \
  -d '{"message": "Quanto eu gastei no total e em qual categoria gastei mais?"}'
```

(As respostas da IA variam um pouco a cada chamada.)

### 3. Pelos endpoints REST

```bash
# cadastrar (valor em centavos: 8000 = 80 reais)
curl -X POST http://localhost:8080/transactions \
  -H "Content-Type: application/json" \
  -d '{"description": "Compras no mercado", "category": "GROCERIES", "amount": 8000}'

# listar uma categoria
curl http://localhost:8080/transactions/GROCERIES

# resumo dos gastos
curl http://localhost:8080/transactions/summary
```

Exemplo de resposta do resumo:

```json
{
  "transactionCount": 3,
  "total": 242.5,
  "categories": [
    { "category": "AUTO", "transactionCount": 1, "total": 150.0 },
    { "category": "GROCERIES", "transactionCount": 2, "total": 92.5 }
  ]
}
```

Erro de validação (`amount` igual a zero e descrição vazia), resposta `400` parecida com:

```json
{
  "title": "Requisição inválida",
  "status": 400,
  "detail": "Alguns campos da requisição são inválidos.",
  "errors": {
    "description": "informe a descrição do gasto",
    "amount": "o valor deve ser maior que zero (em centavos)"
  }
}
```

## Endpoints

| Método | Caminho | O que faz |
|---|---|---|
| `POST` | `/transactions` | Cadastra uma transação (valor em centavos) |
| `GET` | `/transactions/{categoria}` | Lista as transações de uma categoria |
| `GET` | `/transactions/summary` | Total geral e total por categoria (**novo**) |
| `POST` | `/transactions/ai/text` | Envia um pedido em texto para o assistente (**novo**) |
| `POST` | `/transactions/ai` | Envia um áudio (`file`) e recebe a resposta em MP3 |

Categorias: `GROCERIES` (mercado), `PHARMA` (farmácia), `AUTO` (carro e transporte), `RESTAURANT` (restaurante), `SHOPPING` (compras) e `OTHER` (outros).

## Estrutura do projeto

O projeto mantém a arquitetura em camadas usada em toda a trilha:

```text
src/main/java/dio/budgeting
├── domain/            Transaction, Category e o contrato TransactionRepository
├── application/       casos de uso (também expostos como ferramentas da IA)
│   ├── PersistTransactionUseCase
│   ├── ListTransactionsByCategoryUseCase
│   └── SummarizeExpensesUseCase        (novo)
└── infrastructure/
    ├── ai/            BudgetAssistant e SpringAiBudgetAssistant (novo)
    ├── http/          TransactionController e ApiExceptionHandler (novo)
    └── persistence/   entidade e repositório JPA
```

## O que aprendi

- Como o Spring AI conecta um modelo de linguagem a código de verdade: com `@Tool`, um caso de uso comum vira uma ferramenta que a IA decide quando chamar.
- Que a descrição das ferramentas e o prompt de sistema influenciam muito o resultado. Explicar as categorias e a conversão para centavos deixou o assistente bem mais preciso.
- Que a IA não substitui as regras de negócio: as validações ficam no domínio, porque o modelo pode mandar dados errados, e o erro volta para ele explicar ao usuário.
- Que separar a IA atrás de uma interface deixa o código testável sem depender de chave, rede ou custo.
- Como montar o fluxo completo de voz: transcrição, ChatClient com ferramentas e síntese de fala.

## Próximos passos

- Guardar a data de cada gasto e permitir consultas por período ("quanto gastei este mês?").
- Permitir apagar ou corrigir um gasto pela voz.
- Documentar a API com OpenAPI/Swagger.

## Créditos

Projeto base: [dio-spring-boot-learning-track](https://github.com/digitalinnovationone/dio-spring-boot-learning-track), da DIO, apresentado nas aulas do expert Thiago Poiani.
