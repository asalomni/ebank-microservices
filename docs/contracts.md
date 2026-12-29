# Shared contracts

Change this file only if all four members agree.

- **Identity**: the owner of an account, credit or statement is the Keycloak user ID (`sub` in the token).
- **Demo users** (password `1234`): `client1` = `11111111-1111-1111-1111-111111111111`, `client2` = `22222222-2222-2222-2222-222222222222`, `advisor` = `33333333-3333-3333-3333-333333333333`.
- **Roles**: `CLIENT`, `ADVISOR`, `BOT` (chatbot), `BATCH` (monthly job).
- **New ports**: `data-analytics-service` 8070, `releves-service` 8071.

## Endpoints (through the gateway: `http://localhost:8080/SERVICE-NAME/...`)

| Service | Endpoint | Role |
|---|---|---|
| ebank-service | `GET /accounts` | ADVISOR |
| ebank-service | `GET /accounts/mine` | CLIENT |
| ebank-service | `POST /accounts/{id}/operations` with `{"type":"DEBIT","amount":100}` | CLIENT (own account), ADVISOR |
| ebank-service | `GET /accounts/{id}/operations?month=2026-11` | CLIENT (own account), ADVISOR |
| ebank-service | `GET /operations?month=2026-11` | BATCH |
| data-analytics-service | `GET /analytics?from=2026-11-01&to=2026-11-30` | ADVISOR |
| releves-service | `POST /statements/run?month=2026-11` | ADVISOR |
| releves-service | `GET /statements/mine` | CLIENT |
| releves-service | `GET /statements/{id}/download` | CLIENT (own statement) |

## Kafka event: topic `account-operations`, key = `accountId`

```json
{
  "eventId": "7d0c1c52-1f0e-4a55-9f7e-2f1f6f0a9b11",
  "operationId": 42,
  "accountId": "ACC-001",
  "ownerId": "11111111-1111-1111-1111-111111111111",
  "type": "DEBIT",
  "amount": 250.00,
  "balanceAfter": 4750.00,
  "date": "2026-11-14T10:32:00Z"
}
```

`GET /operations` returns the same fields without `eventId`, oldest first. Months and days are in UTC.
