# Script de démonstration (5 min 30)

Avant 18h : suivre `LANCER.md` puis ouvrir http://localhost:5173 (version React).
Ouvrir deux fenêtres : normale = client, privée = agent. Mot de passe : password123.
Préparer un fichier capture.png.

| Temps | Action | À dire |
|---|---|---|
| 0:00-1:20 | alice@client.tn > Nouveau ticket, titre « Impossible d'accéder au VPN », description « Erreur depuis ce matin » > Appliquer > Enregistrer > joindre capture.png | « La priorité est suggérée par des règles de mots-clés, explicables et testées. Elle fixe le SLA : 8 h pour Haute. » |
| 1:20-2:40 | sarah@helpdesk.local > ouvrir le ticket > Assignation automatique > commenter > Résolu | « Le ticket va à l'agent le moins chargé. Le workflow contrôle les transitions et remplit l'historique. » |
| 2:40-3:40 | Tableau de bord | « SLA respecté, priorités, charge des agents, tickets hors délai. » |
| 3:40-4:30 | alice : montrer que le menu n’a pas de tableau de bord, puis `curl -i -u alice@client.tn:password123 http://localhost:8080/api/dashboard` (403) | « Les droits sont vérifiés côté serveur. » |
| 4:30-5:30 | Terminal : `curl -u sarah@helpdesk.local:password123 "http://localhost:8080/api/tickets?status=OPEN"` | « La même logique métier sert l'interface web et l'API REST JSON. » |

## Questions possibles
- **Est-ce de l'IA ?** Non, des règles par mots-clés (`PriorityAdvisor`). Limite : ne comprend ni le contexte ni la négation.
- **Comment est choisi l'agent ?** Le moins de tickets ouverts ou en cours (`WorkloadService`).
- **Comment est calculé le taux SLA ?** Tickets actifs dans les délais / tickets actifs.
- **Quelle architecture ?** 3 tiers : React, API Spring Boot (JSON), PostgreSQL via JPA. L’ancienne interface Thymeleaf reste disponible.
