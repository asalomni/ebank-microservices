# Architecture E-Bank

```mermaid
flowchart LR
    NG["Application Angular"] -->|"1. Connexion OpenID Connect"| KC["Keycloak"]
    NG -->|"2. Requêtes HTTP + JWT"| GW["API Gateway"]
    TG["Utilisateur Telegram"] <--> TAPI["Telegram API"] <--> BOT["ebank-bot<br/>Agent IA"]
    BOT <--> LLM["LLM"]
    BOT -->|"jeton de service"| KC

    GW --> CS["customer-service"]
    GW --> ES["ebank-service"]
    GW --> CR["credit-service"]
    GW --> NS["notification-service"]
    GW --> AN["data-analytics-service<br/>Kafka Streams"]
    GW --> RS["releves-service<br/>Spring Batch"]
    GW --> BOT

    BOT -->|"MCP"| CS
    BOT -->|"MCP"| ES
    BOT ==>|"MCP : submitCredit"| CR
    ES <-->|"OpenFeign + Circuit Breaker"| CS
    RS -->|"lecture des opérations"| ES
    RS --> DB[("BD Relevés")]

    ES -->|"account-operations"| K[["Apache Kafka"]]
    K --> AN
    CR -->|"credit-events"| K
    K --> NS
```

Toutes les applications Spring utilisent aussi `discovery-service` (Eureka). `config-service` leur fournit la configuration, sauf à `ebank-bot`, qui garde la sienne.

## Dépôt depuis Angular

```mermaid
sequenceDiagram
    actor C as Client
    participant A as Angular
    participant K as Keycloak
    participant G as Gateway
    participant S as credit-service
    C->>A: Se connecter
    A->>K: Redirection OpenID Connect (code + PKCE)
    K-->>A: Jeton JWT
    C->>A: Montant, durée, confirmation
    A->>G: POST /CREDIT-SERVICE/credits + JWT
    G->>G: Vérifie le jeton
    G->>S: Transmet la demande + JWT
    S->>S: Vérifie le rôle CLIENT, enregistre
    S-->>C: Référence, « En attente »
```

## Dépôt depuis Telegram

```mermaid
sequenceDiagram
    actor C as Client
    participant A as Angular (session authentifiée)
    participant B as ebank-bot
    participant K as Keycloak
    participant S as credit-service (MCP)
    C->>A: Demande un code de liaison
    A-->>C: Code valable 5 minutes
    C->>B: /link CODE
    B->>S: MCP linkTelegram
    S->>S: Associe le chat à l'identité Keycloak
    C->>B: /credit, montant, durée
    B-->>C: Récapitulatif
    C->>B: OUI
    B->>K: Jeton de service (rôle BOT)
    B->>S: MCP submitCredit + jeton
    S-->>B: Référence
    B-->>C: Référence
```

Sans « OUI », `submitCredit` n'est jamais appelé : aucune demande n'est créée.
Le bot appelle lui-même les outils de crédit. Le LLM ne les reçoit pas, il ne peut donc ni déposer une demande ni choisir l'identité d'un client.
