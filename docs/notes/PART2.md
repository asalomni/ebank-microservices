# Part 2: credit, chatbot and notifications

**Branch:** `part2-credit-bot`

**Use this zip:** in your clone, run `git switch part2-credit-bot`, extract the zip into the repository folder and replace the files. Then open the root `pom.xml` in IntelliJ.

**What was added**
- `credit-service`: the channel (`ANGULAR` or `TELEGRAM`) of each request, French labels, and a request is no longer reported as failed when only Kafka is down.
- `ebank-bot`: one Keycloak token for all its MCP calls (`BotToken`), `/chat` for advisors only with one conversation per user.
- `CreditConversation`: the Telegram dialogue. The MCP tool is called only after `OUI`.
- Angular: confirmation step, channel, French statuses, refresh every 5 seconds.
- Tests: interrupted dialogue, access by another client, second decision, repeated event.

**Telegram setup**
1. In Telegram, open @BotFather, send `/newbot` and copy the token.
2. In IntelliJ, open Run > Edit Configurations > `EbankBotApplication` > Environment variables and add:
   `OPENAI_API_KEY=...;TELEGRAM_ENABLED=true;TELEGRAM_TOKEN=...;TELEGRAM_USERNAME=...`
3. Start Keycloak, `customer-service`, `ebank-service` and `credit-service` before the bot.
4. Only advisors' chat IDs may question the AI on Telegram. Send `/id` to the bot, then add the number to `AI_ALLOWED_CHAT_IDS`.

IntelliJ may save run configurations in `.idea`, which Git ignores. Do not tick "Store as project file" for this one: it contains your keys.

**Merge order:** first or second. It must be merged before part 1, which locks the MCP address of `customer-service`, and together with part 3, which locks the one of `ebank-service`.

**Be ready to explain:** why the credit tools are called by the bot and never given to the LLM, how the one-time code proves the client's identity, and how a repeated event gives one notification.
