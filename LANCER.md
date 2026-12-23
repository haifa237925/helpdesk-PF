# Lancer la version 3-tiers
1. `docker compose up -d`
2. `mvn spring-boot:run "-Dspring-boot.run.profiles=demo,pg"`
3. Autre terminal : `cd frontend`, `npm install`, `npm run dev`
4. Ouvrir http://localhost:5173 (alice@client.tn ou sarah@helpdesk.local, password123)

Secours sans Docker : retirer `,pg` (base H2). Secours sans React : http://localhost:8080
