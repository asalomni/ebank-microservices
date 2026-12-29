# Part 4: monthly statements

**Branch:** `part4-statements`

**Use this zip:** in your clone, run `git switch part4-statements`, extract the zip into the repository folder and replace the files. Then open the root `pom.xml` in IntelliJ.

**What was added** (all in `releves-service`, port 8071)
- `OperationsReader` (ItemReader): reads the month from `ebank-service` and groups it by account.
- `StatementProcessor` (ItemProcessor): opening and closing balances, total debits and credits.
- `StatementWriter` (ItemWriter): replaces an existing statement instead of adding a second one. The table also has a unique constraint on account + month.
- `StatementLauncher`: automatic run on the first day of the month, or on demand by an advisor.
- Angular page `Relevés`: list, details and PDF for the client; run button for the advisor.
- Tests: the calculation, and the real job run twice for the same month.

**Start order:** Docker, config, discovery, `ebank-service`, then `releves-service`.

**Test (needs part 3 merged)**
1. As `advisor`, open `Relevés` and generate last month: 4 statements.
2. Run it again: still 4 statements.
3. As `client1`, open the statement of `ACC-001` and check: opening 5 000.00, debits 4 050.40, credits 8 000.00, closing 8 949.60.
4. Download the PDF.

Before part 3 is merged, you can still run `StatementJobTest` in IntelliJ: it replaces `ebank-service` with fictitious data.

**Merge order:** after part 3.

**Be ready to explain:** the three roles reader / processor / writer, why the job has its own Keycloak account, and why a start time is added to the job parameters.
