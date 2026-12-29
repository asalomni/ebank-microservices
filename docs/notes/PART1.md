# Part 1: security, gateway and Angular shell

**Branch:** `part1-security`

**Use this zip:** in your clone, run `git switch part1-security`, extract the zip into the repository folder and replace the files. Then open the root `pom.xml` in IntelliJ.

**What was added**
- `gateway-service/SecurityConfig`: every request needs a valid Keycloak token. CORS moved here from the config file.
- `customer-service`: roles, `GET /customers/me`, and an `ownerId` that links each customer to a Keycloak user.
- Angular: login on the Keycloak page (`auth.ts`, using `keycloak-js`), automatic token renewal, account page with an operation form.
- `keycloak/ebank-realm.json`: password login from Angular is turned off.
- README, `docs/architecture.md` and a GitHub Actions build.

**First run**
1. Run `npm install` in `angular-front`: it downloads `keycloak-js` and updates `package-lock.json`. Commit that file too.
2. Keycloak imports the realm only once. If it already ran before: `docker compose down`, then start again.

**Test**
- Log in as `client1`. The password page must be on port 8180.
- `curl.exe -i http://localhost:8080/CUSTOMER-SERVICE/customers` returns 401.

**Merge order:** after part 2 (the chatbot must send its token first) and part 3 (`/accounts/mine` and operations).

**Be ready to explain:** the difference between 401 and 403, why the services check the token again after the gateway, and what PKCE protects.
