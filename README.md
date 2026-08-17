# OrderFlow API

## Descrição

OrderFlow API é uma API REST para gerenciamento de clientes, produtos e pedidos, construída em **Java 21** com **Spring Boot** e **Maven**. O projeto foi criado do zero (opção "criar e evoluir um projeto próprio") como desafio prático do curso *Design Patterns com Java: Dos Clássicos (GoF) ao Spring Framework*.

## Objetivo

O projeto foi desenvolvido como desafio prático de Design Patterns com Java, aplicando de forma real e justificável quatro padrões clássicos do GoF (Strategy, Facade, Singleton e Chain of Responsibility) combinados com os recursos naturais do Spring (Injeção de Dependência, Inversão de Controle, Beans, camada de serviço e Spring Data JPA).

## Status do projeto

* Java 21 + Spring Boot 3.3 + Maven
* `mvn clean compile` executado com sucesso em ambiente local
* `mvn test` executado com sucesso (15 testes, 0 falhas) em ambiente local, antes da rodada de correções descrita abaixo
* Aplicação sobe normalmente com Tomcat embarcado na porta 8080, com H2 e JPA inicializando sem erros
* Após uma revisão de código, os pontos abaixo foram corrigidos e novos testes foram adicionados (ver [Histórico de revisão](#histórico-de-revisão))
* **Importante:** o ambiente em que este README foi escrito não tem acesso ao Maven Central, então as correções desta rodada não puderam ser recompiladas/re-testadas automaticamente aqui. Rode `mvn clean verify` localmente antes de publicar, para confirmar que tudo continua verde após as mudanças.

## Tecnologias

* Java 21
* Spring Boot 3.3
* Spring Web
* Spring Data JPA
* Hibernate
* H2 Database (em memória)
* Bean Validation
* Maven
* JUnit 5 / Mockito

## Design Patterns

### Strategy

**O que é:** permite definir uma família de algoritmos, encapsular cada um deles e torná-los intercambiáveis, sem que o cliente do algoritmo precise saber qual implementação está sendo usada.

**Por que foi utilizado:** o cálculo de desconto de um pedido pode variar (sem desconto, desconto percentual, desconto para pedidos grandes). Em vez de um bloco `if/else` na lógica do pedido, cada regra vira uma classe própria.

**Onde está no projeto:**

* `patterns/strategy/DiscountStrategy.java` — interface do contrato.
* `patterns/strategy/NoDiscountStrategy.java`, `PercentageDiscountStrategy.java`, `LargeOrderDiscountStrategy.java` — implementações concretas, cada uma um `@Component` gerenciado pelo Spring.
* `patterns/strategy/DiscountStrategySelector.java` — recebe todas as estratégias via injeção de dependência (`List<DiscountStrategy>`) e seleciona a estratégia correta em tempo de execução, seja pelo tipo informado na requisição, seja automaticamente pelo valor do pedido.

### Facade

**O que é:** fornece uma interface simplificada para um subsistema complexo, escondendo os detalhes de coordenação entre várias classes.

**Por que foi utilizado:** criar e finalizar um pedido envolve várias etapas (validar cliente, validar produtos, montar itens, calcular total, aplicar desconto, persistir, dar baixa em estoque). O Controller não deveria conhecer todos esses passos.

**Onde está no projeto:**

* `patterns/facade/OrderFacade.java` — coordena `CustomerService`, `OrderService`, a cadeia de validação (Chain of Responsibility) e o `DiscountStrategySelector` (Strategy). O `OrderController` chama apenas `orderFacade.createOrder(...)` e `orderFacade.finalizeOrder(...)`.

### Singleton

**O que é:** garante que uma classe tenha apenas uma instância e fornece um ponto global de acesso a ela.

**Como foi implementado:** de forma **manual e clássica (GoF)**, com construtor privado e `getInstance()` com *double-checked locking*, na classe `patterns/singleton/ApplicationConfiguration.java`. Ela guarda configurações globais e imutáveis (ex.: valor mínimo de pedido, prefixo de número de pedido).

**Diferença para o Singleton gerenciado pelo Spring:** o Spring já gerencia **todos** os seus Beans (`@Service`, `@Component`, `@Repository`, etc.) com escopo singleton por padrão — ou seja, o container garante uma única instância por contexto da aplicação, com testabilidade e inversão de controle. Por esse motivo, um Singleton manual **não** foi usado para nenhuma classe de negócio do projeto (isso seria redundante e prejudicaria a testabilidade); ele foi aplicado apenas nesta classe utilitária de configuração, com o objetivo didático de demonstrar o padrão GoF clássico funcionando "na mão", fora do container Spring. Em uma aplicação real, o mais recomendado seria simplesmente usar um `@Component`/`@ConfigurationProperties` gerenciado pelo Spring.

**Onde ele participa de verdade do fluxo:** o `MinimumOrderValueValidator` (parte da Chain of Responsibility) consulta `ApplicationConfiguration.getInstance().getMinimumOrderValue()` para saber o valor mínimo de pedido, em vez de ter esse valor duplicado como constante local. Assim o Singleton não fica isolado — ele é a única fonte de verdade para essa configuração.

### Chain of Responsibility

**O que é:** permite passar uma requisição por uma cadeia de manipuladores, onde cada um decide processá-la e/ou repassá-la ao próximo.

**Por que foi utilizado:** validar um pedido exige checar várias regras independentes (cliente existe, itens são válidos, produtos existem e têm estoque, valor mínimo é atingido). Isolar cada regra em um handler evita um método gigante cheio de `if`.

**Onde está no projeto:**

* `patterns/chain/OrderValidationHandler.java` — classe abstrata base.
* `CustomerExistsValidator` → `OrderItemsValidator` → `ProductsAvailableValidator` → `MinimumOrderValueValidator` — cada um verifica uma regra e repassa para o próximo, ou lança exceção interrompendo a cadeia.
* `OrderValidationChainBuilder.java` — monta a cadeia uma única vez (`@PostConstruct`) e expõe o primeiro elo para a `OrderFacade`.

## Arquitetura

```text
orderflow-api/
├── pom.xml
├── README.md
├── .gitignore
└── src/
    ├── main/
    │   ├── java/com/orderflow/
    │   │   ├── OrderFlowApplication.java
    │   │   ├── controller/        (CustomerController, ProductController, OrderController)
    │   │   ├── dto/                (Requests de entrada)
    │   │   ├── model/              (Customer, Product, Order, OrderItem, OrderStatus)
    │   │   ├── repository/         (Spring Data JPA)
    │   │   ├── service/            (CustomerService, ProductService, OrderService)
    │   │   ├── patterns/
    │   │   │   ├── strategy/       (Strategy - descontos)
    │   │   │   ├── facade/         (Facade - OrderFacade)
    │   │   │   ├── singleton/      (Singleton GoF - ApplicationConfiguration)
    │   │   │   └── chain/          (Chain of Responsibility - validação de pedidos)
    │   │   └── exception/          (Exceções + @RestControllerAdvice)
    │   └── resources/
    │       └── application.properties
    └── test/java/com/orderflow/
        ├── strategy/
        ├── chain/
        ├── facade/
        └── controller/
```

## Fluxo de criação de pedido (Design Patterns na prática)

```text
POST /api/orders
        ↓
OrderController
        ↓
OrderFacade
        ↓
Validation Chain (CustomerExists → OrderItems → ProductsAvailable → MinimumOrderValue)
        ↓
CustomerService / OrderService (montagem do pedido)
        ↓
DiscountStrategySelector → DiscountStrategy (Strategy)
        ↓
OrderRepository (persistência via Spring Data JPA)
```

## Como executar

Pré-requisitos: Java 21 e Maven instalados (ou use o wrapper, se adicionado ao repositório).

```bash
mvn spring-boot:run
```

Ou gerando o artefato e executando o jar:

```bash
mvn clean package
java -jar target/orderflow-api-1.0.0.jar
```

A aplicação sobe por padrão em `http://localhost:8080`. O console do H2 fica disponível em `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:orderflowdb`, usuário `sa`, senha em branco).

## Endpoints

### Clientes

| Método | Rota                  | Descrição               |
| ------ | --------------------- | ----------------------- |
| POST   | `/api/customers`      | Cria um cliente         |
| GET    | `/api/customers`      | Lista todos os clientes |
| GET    | `/api/customers/{id}` | Busca cliente por id    |
| PUT    | `/api/customers/{id}` | Atualiza um cliente     |
| DELETE | `/api/customers/{id}` | Remove um cliente       |

### Produtos

| Método | Rota                 | Descrição               |
| ------ | -------------------- | ----------------------- |
| POST   | `/api/products`      | Cria um produto         |
| GET    | `/api/products`      | Lista todos os produtos |
| GET    | `/api/products/{id}` | Busca produto por id    |
| PUT    | `/api/products/{id}` | Atualiza um produto     |
| DELETE | `/api/products/{id}` | Remove um produto       |

### Pedidos

| Método | Rota                        | Descrição                               |
| ------ | --------------------------- | --------------------------------------- |
| POST   | `/api/orders`               | Cria um pedido (via OrderFacade)        |
| GET    | `/api/orders`               | Lista todos os pedidos                  |
| GET    | `/api/orders/{id}`          | Busca pedido por id                     |
| PUT    | `/api/orders/{id}/status`   | Atualiza o status do pedido             |
| POST   | `/api/orders/{id}/finalize` | Finaliza o pedido e dá baixa no estoque |

## Exemplos

### Criar cliente

```json
POST /api/customers
{
  "name": "Maria Silva",
  "email": "maria.silva@example.com"
}
```

### Criar produto

```json
POST /api/products
{
  "name": "Teclado Mecânico",
  "description": "Teclado mecânico RGB ABNT2",
  "price": 350.00,
  "stock": 20
}
```

### Criar pedido

```json
POST /api/orders
{
  "customerId": 1,
  "items": [
    { "productId": 1, "quantity": 2 }
  ],
  "discountType": "PERCENTAGE"
}
```

O campo `discountType` é opcional (`NONE`, `PERCENTAGE` ou `LARGE_ORDER`). Se omitido, a estratégia é escolhida automaticamente conforme o valor total do pedido.

### Resposta de pedido

```json
{
  "id": 1,
  "customer": { "id": 1, "name": "Maria Silva", "email": "maria.silva@example.com" },
  "items": [
    {
      "id": 1,
      "product": { "id": 1, "name": "Teclado Mecânico", "price": 350.00, "stock": 20 },
      "quantity": 2,
      "unitPrice": 350.00,
      "subtotal": 700.00
    }
  ],
  "totalAmount": 700.00,
  "discountAmount": 35.00,
  "finalAmount": 665.00,
  "status": "CREATED",
  "createdAt": "2026-08-17T12:00:00"
}
```

### Exemplo de erro de validação

```json
{
  "timestamp": "2026-08-17T12:00:00",
  "status": 400,
  "message": "Quantidade deve ser maior que zero"
}
```

## Regras de negócio implementadas

1. Produto não pode ter preço negativo ou zero (`@Positive`).
2. Estoque não pode ser negativo (`@PositiveOrZero`).
3. Pedido não pode ser criado sem itens (`OrderItemsValidator`).
4. Quantidade de item deve ser maior que zero (`OrderItemsValidator`).
5. Pedido não pode ser criado para cliente inexistente (`CustomerExistsValidator`).
6. Pedido não pode conter produto inexistente ou inativo (`ProductsAvailableValidator`).
7. Não é permitido comprar quantidade maior que o estoque disponível (`ProductsAvailableValidator`).
8. Subtotal do item = quantidade × preço unitário.
9. Total do pedido = soma dos subtotais dos itens.
10. Desconto aplicado via `DiscountStrategy`, escolhida manual ou automaticamente.
11. Pedido inválido não pode ser finalizado (a cadeia de validação roda antes da criação).
12. Estoque é atualizado somente na finalização do pedido (`OrderService.finalizeOrder`), método anotado com `@Transactional` para garantir que, se a baixa de estoque de algum item falhar, nenhuma alteração parcial seja persistida.
13. Pedido `COMPLETED` ou `CANCELLED` não pode ter status alterado (`guardAgainstFinalizedOrderChange`).
14. E-mail duplicado é rejeitado tanto na criação quanto na atualização de cliente (`CustomerService.update` só permite manter o próprio e-mail ou trocar para um e-mail ainda não usado).
15. `discountType` inválido (fora de `NONE`, `PERCENTAGE`, `LARGE_ORDER`) é rejeitado com 400 em vez de ser ignorado silenciosamente (`DiscountStrategySelector`).

## Testes

Para executar os testes:

```bash
mvn test
```

Testes criados:

**Strategy** (`DiscountStrategyTest`)

* desconto zero (`NoDiscountStrategy`);
* desconto percentual de 5% (`PercentageDiscountStrategy`);
* desconto de 10% para pedido grande (`LargeOrderDiscountStrategy`);
* fronteiras do `DiscountStrategySelector`: R$ 99,99 → `NONE`, R$ 100,00 → `PERCENTAGE`, R$ 500,00 → `PERCENTAGE`, R$ 500,01 → `LARGE_ORDER`;
* `discountType` desconhecido (ex.: `"BANANA"`) é rejeitado com `BusinessException`.

**Chain of Responsibility** (`OrderValidationChainTest`)

* pedido válido passa por toda a cadeia sem exceção;
* cliente inexistente interrompe a cadeia (`ResourceNotFoundException`);
* produto inexistente interrompe a cadeia (`ResourceNotFoundException`);
* quantidade inválida interrompe a cadeia (`BusinessException`);
* estoque insuficiente interrompe a cadeia (`BusinessException`);
* produto inativo interrompe a cadeia (`BusinessException`);
* valor total abaixo do mínimo (vindo do Singleton `ApplicationConfiguration`) interrompe a cadeia (`BusinessException`).

**Facade** (`OrderFacadeTest`, teste de integração com Spring/H2)

* criação de pedido e cálculo correto do total;
* aplicação automática do desconto para pedido grande;
* finalização do pedido com baixa de estoque.

**Controllers** (`OrderFlowControllerTest`, teste de integração com MockMvc)

* criação e listagem de clientes;
* rejeição de cliente com e-mail inválido;
* criação de produto;
* rejeição de produto com preço negativo ou estoque negativo;
* retorno 404 para pedido, cliente e produto inexistentes;
* rejeição de e-mail duplicado na criação e na atualização de cliente;
* permissão de atualização de cliente mantendo o próprio e-mail;
* fluxo HTTP completo de pedido: `POST /api/orders` → `POST /api/orders/{id}/finalize` (com verificação de baixa de estoque) e `PUT /api/orders/{id}/status`;
* rejeição de pedido com estoque insuficiente, `discountType` inválido ou cliente inexistente via HTTP.

## Objetivo acadêmico

Este projeto foi desenvolvido para consolidar, na prática, conhecimentos sobre Design Patterns (GoF), Java 21, Spring Boot e construção de APIs REST, servindo como entrega do desafio final do curso *Design Patterns com Java: Dos Clássicos (GoF) ao Spring Framework*.

## Histórico de revisão

Após a primeira versão do projeto (build validado localmente: `mvn clean compile`, `mvn test` com 15/15 e `mvn clean verify`, todos com sucesso), uma revisão de código apontou os seguintes ajustes, já aplicados nesta versão:

1. **`GlobalExceptionHandler`** passou a logar (`log.error`) qualquer exceção não mapeada antes de responder com 500, em vez de devolver `ex.getMessage()` direto ao cliente. Isso evita expor detalhes internos e facilita diagnosticar problemas reais em produção.
2. **`CustomerService.update`** agora valida e-mail duplicado (só bloqueia se o e-mail mudou e já pertence a outro cliente), evitando uma exceção de constraint do banco vazando como erro genérico.
3. **`OrderService.finalizeOrder`** ganhou `@Transactional`, garantindo que a baixa de estoque de vários itens e a mudança de status do pedido aconteçam como uma única transação atômica.
4. **`MinimumOrderValueValidator`** deixou de ter um valor mínimo duplicado como constante local e passou a consultar `ApplicationConfiguration.getInstance()` (o Singleton GoF), que agora é a única fonte de verdade para essa configuração.
5. **`DiscountStrategySelector`** passou a rejeitar (`400 Bad Request`) um `discountType` desconhecido, em vez de ignorá-lo silenciosamente e cair na seleção automática.
6. Testes adicionais cobrindo os pontos acima e casos de fronteira (ver seção [Testes](#testes)).

## Limitações conhecidas

* **Consulta duplicada de produto:** durante a criação de um pedido, `ProductsAvailableValidator` e `OrderService.buildOrder` consultam o mesmo produto separadamente. Não é um problema para o volume deste desafio, mas em uma aplicação maior valeria a pena carregar os produtos uma única vez e reaproveitar o resultado.

* **Condição de corrida no estoque:** a verificação de estoque disponível (na validação) e a baixa efetiva de estoque (na finalização) não são atômicas entre si nem usam lock otimista/pessimista. Em cenários de alta concorrência, dois pedidos simultâneos poderiam, em teoria, "passar" na validação antes de qualquer um dar baixa no estoque. Para produção, seria necessário controle transacional mais rígido (ex.: lock otimista com `@Version` na entidade `Product`, ou atualização condicional de estoque). Fora de escopo para este desafio acadêmico.

* **Sem máquina de estados para `OrderStatus`:** o endpoint `PUT /api/orders/{id}/status` impede alterações em pedidos `COMPLETED`/`CANCELLED`, mas não restringe todas as transições intermediárias (ex.: ir de `CREATED` direto para `COMPLETED` manualmente, sem passar por `CONFIRMED`). Uma melhoria futura seria formalizar as transições válidas.

* **Banco de dados H2 em memória:** os dados são perdidos a cada reinício da aplicação. Para produção, seria necessário configurar um banco persistente (PostgreSQL/MySQL) e ajustar `application.properties`.

* **Build desta rodada de correções não re-verificado neste ambiente:** as correções listadas em "Histórico de revisão" foram implementadas em um ambiente sem acesso ao Maven Central, então não puderam ser recompiladas/re-testadas automaticamente aqui. Recomenda-se rodar `mvn clean verify` localmente antes de publicar, para confirmar que os 15 testes originais continuam passando e que os novos testes também passam.
