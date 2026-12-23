# HelpDesk — gestion de tickets de support (Spring Boot 4 + Thymeleaf)

Application web JEE de gestion de tickets de support : les clients signalent un problème, les agents le traitent,
l'administrateur supervise. Elle applique tout le cours : Spring Boot, Thymeleaf, SOLID, Java 21, tests.

## Lancer
```bash
mvn spring-boot:run        # http://localhost:8080  (sinon : --server.port=8081)
mvn test                   # tests unitaires + intégration
```

### Comptes de démonstration (mot de passe : `password123`)
| Rôle | Email |
|---|---|
| Administrateur | admin@helpdesk.local |
| Agents | sarah@helpdesk.local, omar@helpdesk.local |
| Clients | alice@client.tn, karim@client.tn |

### Profil production (PostgreSQL)
```bash
docker compose up -d                                   # base PostgreSQL locale
set ADMIN_PASSWORD=MonMotDePasse                       # (PowerShell : $env:ADMIN_PASSWORD="...")
mvn spring-boot:run "-Dspring-boot.run.profiles=prod"
```
Variables : `DB_URL`, `DB_USER`, `DB_PASSWORD`, `UPLOAD_DIR`, `ADMIN_PASSWORD`. Le profil `prod` ne charge pas les données de démonstration.

---

## Fonctionnalités
- **Connexion et rôles** (Spring Security) : CLIENT, AGENT, ADMIN, mots de passe hachés BCrypt, protection CSRF.
- **Tickets** : création avec validation, liste, détail, assignation, changement de statut selon un workflow, changement de priorité, historique automatique, SLA par priorité (tickets en retard en rouge).
- **Recherche, filtres, tri et pagination** : mot-clé, statut, priorité, demandeur ; tri par date, échéance ou titre ; 8 tickets par page.
- **Commentaires** sur chaque ticket (notification à l'autre partie).
- **Pièces jointes** : upload (png, jpg, pdf, txt, log, csv, 5 Mo max), téléchargement sécurisé.
- **Tableau de bord** et **export CSV** (agents et admin).
- **Gestion des utilisateurs** (admin).
- **Notifications email simulées**, envoyées en arrière-plan dans des **virtual threads**.
- **API REST JSON** avec authentification HTTP Basic.
- **Internationalisation** FR / EN.

### Qui peut faire quoi
| Action | Client | Agent | Admin |
|---|:-:|:-:|:-:|
| Voir ses propres tickets | ✔ | ✔ | ✔ |
| Voir tous les tickets | ✘ | ✔ | ✔ |
| Créer un ticket | ✔ (pour lui) | ✘ | ✔ |
| Commenter / joindre un fichier | ✔ (ses tickets) | ✔ | ✔ |
| Assigner, changer statut et priorité | ✘ | ✔ | ✔ |
| Tableau de bord, export CSV | ✘ | ✔ | ✔ |
| Gérer les utilisateurs | ✘ | ✘ | ✔ |

### Workflow du ticket
```
OPEN ──assignation──▶ IN_PROGRESS ──▶ RESOLVED ──▶ CLOSED
  │                     ▲  │            │
  └──────▶ CLOSED       └──┘◀───────────┘ (réouverture)
```
Toute autre transition lève `InvalidTransitionException` (message dans l'interface, `409` dans l'API).

---

## API REST
Authentification : HTTP Basic (email + mot de passe). Réponses et erreurs en JSON.

| Méthode | URL | Description |
|---|---|---|
| GET | `/api/tickets?q=&status=&priority=&requesterId=&page=0&size=10&sort=createdAt` | recherche paginée |
| GET | `/api/tickets/{id}` | détail d'un ticket |
| POST | `/api/tickets` | créer (`title`, `description`, `priority`, `requesterId` pour admin) |
| PATCH | `/api/tickets/{id}/status` | changer le statut (agent/admin) : `{"status":"IN_PROGRESS"}` |
| GET / POST | `/api/tickets/{id}/comments` | lire / ajouter un commentaire : `{"content":"..."}` |

Codes : 200, 201, 400 (validation), 401, 403, 404, 409 (transition interdite).

```bash
curl -u sarah@helpdesk.local:password123 "http://localhost:8080/api/tickets?status=OPEN"
curl -u alice@client.tn:password123 -H "Content-Type: application/json" \
     -d '{"title":"Panne VPN","description":"Impossible de me connecter","priority":"HIGH"}' \
     http://localhost:8080/api/tickets
```

---

## Réponses à la grille « Project evaluation »

**1. Idée générale.** Plateforme de gestion de tickets de support avec workflow, SLA, échanges (commentaires, pièces jointes), tableau de bord et API.

**2. Modules.** (1) Tickets (2) Utilisateurs et sécurité (3) Échanges : commentaires et pièces jointes (4) Suivi et statistiques (5) Notifications (6) Export et API REST.

**3. Fonctionnalités par module.**
| Module | Fonctionnalités |
|---|---|
| Tickets | créer, rechercher/filtrer/paginer, détail, assigner, changer statut et priorité, historique |
| Utilisateurs et sécurité | connexion, rôles, créer des utilisateurs, mots de passe hachés |
| Échanges | commentaires, upload et téléchargement de pièces jointes |
| Suivi | compteurs par statut, tickets en retard (SLA dépassé) |
| Notifications | email au client (création, statut, commentaire), à l'agent (assignation, commentaire) |
| Export / API | CSV, API REST JSON |

**4. Acteurs.** Client, Agent, Administrateur.

**5. Fonctionnalités par acteur.** Voir le tableau « Qui peut faire quoi » ci-dessus.

**6. Workflow.** Voir le schéma du workflow du ticket ci-dessus.

**7. Dépôt Git.** https://github.com/haifa237925/helpdesk

---

## Où chaque notion du cours est appliquée
| Cours | Fichier(s) |
|---|---|
| MVC (Jakarta EE) | `domain` · `service` · `web` · `templates` |
| Spring Boot : starters, auto-config, `application.yml`, profils, Actuator | `pom.xml`, `application*.yml` |
| Injection de dépendances / IoC (constructeur) | tous les `@Service`, `@Controller` |
| Spring Data JPA, Specifications (recherche dynamique) | `repository/*`, `TicketSpecifications` |
| Spring Security | `security/SecurityConfig`, `AppUserDetails`, `TicketAccessPolicy` |
| Bean Validation | `TicketForm`, `UserForm`, `CommentRequest` |
| Gestion des erreurs | `web/GlobalExceptionHandler`, `api/ApiExceptionHandler` |
| **SRP** | `TicketMapper`, `TicketExportService`, `SlaCalculator`, `TicketAccessPolicy`, `TicketDiscussionService`, `AttachmentService` |
| **OCP** | `SlaPolicy` : une nouvelle priorité = un nouveau bean ; `AttachmentStorage` : un nouveau stockage = une nouvelle classe |
| **LSP** | toutes les implémentations de `NotificationService` et `AttachmentStorage` sont interchangeables |
| **ISP** | `TicketQueryService` (lecture) / `TicketCommandService` (écriture) |
| **DIP** | dépendance à des interfaces ; `@Qualifier("virtual")`, `@Qualifier("email")` |
| Java 21 : **sealed** | `TicketEvent` (6 cas) |
| Java 21 : **records** | DTO (`TicketSummary`, `TicketPage`, ...), `FixedSlaPolicy`, événements, requêtes API |
| Java 21 : **record patterns** (switch, imbriqués) | `TicketEventDescriber` |
| Java 21 : **virtual threads** | `VirtualThreadNotificationService`, `spring.threads.virtual.enabled=true` |
| Thymeleaf : `${}` `*{}` `#{}` `@{}` `~{}` | tous les templates |
| Thymeleaf : `th:each`+`iterStat`, `th:if/unless`, `th:switch` | `tickets/list.html`, `users/list.html` |
| Thymeleaf : `th:object` / `th:field` / `th:errors` | `tickets/form.html`, `users/form.html` |
| Thymeleaf : fragments + layout | `layout.html` (`head`, `navbar`, `flash`, `footer`) |
| i18n | `messages.properties` (FR), `messages_en.properties` (EN) |
| Tests : JUnit 5, Mockito (`@Mock`, `@InjectMocks`, `@Captor`), AssertJ | `TicketServiceImplTest`, `AttachmentServiceImplTest`, `TicketAccessPolicyTest`, ... |
| Tests d'intégration (`@SpringBootTest`, MockMvc, sécurité) | `TicketWebTest` |
| Sécurité : CSRF, BCrypt, contrôle d'accès, validation des uploads, anti path-traversal | `SecurityConfig`, `FileSystemAttachmentStorage` |

## Améliorations possibles
- Java 25 (*Scoped Values*, *Flexible Constructor Bodies*) si le JDK 25 est installé.
- BDD avec Cucumber, couverture JaCoCo, analyse SonarQube.
- Migrations de base avec Flyway, Swagger/OpenAPI, envoi réel d'emails.

## Dépannage
- `spring-boot-starter-web` introuvable avec Boot 4 : le remplacer par `spring-boot-starter-webmvc`.
- Port 8080 occupé : `-Dspring-boot.run.arguments=--server.port=8081`.
- Les pages chargent Bootstrap depuis un CDN : connexion internet nécessaire pour le style.
