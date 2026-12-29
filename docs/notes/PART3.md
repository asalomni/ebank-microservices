# Part 3: bank operations and Kafka analytics

**Branch:** `part3-analytics`

**Use this zip:** in your clone, run `git switch part3-analytics`, extract the zip into the repository folder and replace the files. Then open the root `pom.xml` in IntelliJ.

**What was added**
- `ebank-service`: operations (debit and credit), fixed demo accounts in a file database, access limited to the owner or an advisor, and one Kafka event per operation, sent after the database commit.
- `data-analytics-service`: Kafka Streams adds up the number of operations, debits and credits per account and per day.
- Angular page `Statistiques`, refreshed every 3 seconds.
- An MCP tool, `getOperations`, so the AI agent can read the operations of an account.
- Tests for the balance rules and for the Kafka Streams calculation.

**Start order:** Docker (Kafka and Keycloak), config, discovery, `ebank-service`, `data-analytics-service`.

**Test**
1. Log in as `advisor`, open `Statistiques`. With only the demo data: 9 operations, 6 240.65 MAD of debits and 16 000.00 MAD of credits.
2. In another window, add an operation on `Comptes` (page of part 1).
3. The totals change within a few seconds, without reloading.

**If the figures look wrong**
- The demo operations are sent to Kafka once, when the database is created. If Kafka was off at that moment, or its container was deleted, reset everything: stop the services, run `docker compose down`, delete all `data` folders, start again.
- IntelliJ and `start-all.ps1` use different `data` folders. Always start the services the same way.

**Merge order:** together with part 2, which gives the chatbot the token it now needs for `ebank-service`. Before part 1 and part 4, which use the new endpoints.

**Be ready to explain:** why the event is sent after the commit, why the account ID is the Kafka key, and what a time window is.
