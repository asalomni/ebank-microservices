# E-Bank : architecture micro-services agentique

Projet de groupe : plateforme bancaire en Spring Boot, Spring Cloud, Kafka, Spring Batch, Keycloak, MCP et Angular.
Schémas : [docs/architecture.md](docs/architecture.md). Règles communes : [docs/contracts.md](docs/contracts.md).

| Membre | Partie |
|---|---|
| À compléter | 1. Sécurité, gateway, interface Angular |
| À compléter | 2. Crédits, chatbot, notifications |
| À compléter | 3. Opérations bancaires et analyse Kafka |
| À compléter | 4. Relevés mensuels |

## Services

| Module | Port | Rôle |
|---|---|---|
| `config-service` | 8888 | Configuration centralisée |
| `discovery-service` | 8761 | Eureka |
| `gateway-service` | 8080 | Point d'entrée, vérification du JWT |
| `customer-service` | 8056 | Clients, outils MCP |
| `ebank-service` | 8057 | Comptes, opérations, événements Kafka, outils MCP |
| `credit-service` | 8068 | Demandes de crédit, outils MCP |
| `notification-service` | 8069 | Notifications (extension choisie) |
| `data-analytics-service` | 8070 | Statistiques temps réel (Kafka Streams) |
| `releves-service` | 8071 | Relevés mensuels (Spring Batch) |
| `ebank-bot` | 9002 | Agent IA et bot Telegram |
| `angular-front` | 4200 | Interface web |
| Keycloak / Kafka | 8180 / 9092 | Docker |

## Lancement

Prérequis : JDK 21, Node.js, Docker Desktop, une clé API OpenAI pour `ebank-bot`.

```powershell
$env:OPENAI_API_KEY="..."
# Facultatif, pour Telegram :
$env:TELEGRAM_ENABLED="true"; $env:TELEGRAM_TOKEN="..."; $env:TELEGRAM_USERNAME="NomDuBot"

powershell -ExecutionPolicy Bypass -File .\start-all.ps1

cd angular-front
npm install
npm start
```

Ouvrir http://localhost:4200. Ne jamais écrire une clé ou un token dans un fichier du dépôt.

Arrêter Docker avec `docker compose stop`. Pour repartir de zéro : `docker compose down`, puis supprimer tous les dossiers `data`. Il faut faire les deux ensemble, sinon les statistiques Kafka ne correspondent plus aux comptes.

## Comptes de démonstration

Mot de passe : `1234`. Ces comptes et les secrets de `keycloak/ebank-realm.json` sont fictifs et réservés à une utilisation locale.

| Utilisateur | Rôle | Comptes bancaires |
|---|---|---|
| `client1` | CLIENT | ACC-001, ACC-002 |
| `client2` | CLIENT | ACC-003, ACC-004 |
| `advisor` | ADVISOR | Tous (lecture et opérations) |

## Scénarios à tester

1. `client1` dépose un crédit dans Angular, confirme et reçoit une référence.
2. `client1` lie Telegram (`/link CODE`), dépose avec `/credit` puis `OUI`, et reçoit une autre référence.
3. Recommencer `/credit`, puis `/cancel` avant `OUI` : aucune demande n'apparaît.
4. `advisor` retrouve les deux demandes et traite celle de Telegram avec un motif.
5. Le tableau de bord, le statut côté client et la notification sont mis à jour.
6. `client2` appelle `GET /CREDIT-SERVICE/credits/{référence de client1}` : réponse 403.
7. `client1` appelle `GET /CREDIT-SERVICE/credits/stats` : réponse 403.
8. Une nouvelle opération sur un compte actualise la page Statistiques sans recharger.
9. `advisor` génère les relevés du mois précédent ; `client1` vérifie les montants et télécharge le PDF.
10. `advisor` relance le même mois : le nombre de relevés ne change pas.

Pour les scénarios 6 et 7, copier le jeton depuis l'onglet Réseau du navigateur (en-tête `Authorization`), puis :

```powershell
curl.exe -i -H "Authorization: Bearer JETON" http://localhost:8080/CREDIT-SERVICE/credits/stats
```

## Crédits

Projet basé sur [anwarelouardini/ebank-ms-app](https://github.com/anwarelouardini/ebank-ms-app) (Anwar El Ouardini), adapté et étendu par le groupe.
