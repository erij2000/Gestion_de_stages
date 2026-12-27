# Gestion des stages et du suivi des étudiants

Mini-projet Spring Boot, IIT 2026/2027.

| Acteur | Interface | Sécurité | Adresse |
|---|---|---|---|
| Administrateur pédagogique | SSR (Thymeleaf) | Session | `/admin` |
| Enseignant encadrant | SSR (Thymeleaf) | Session | `/encadrant` |
| Étudiant stagiaire | CSR (JavaScript et API REST) | JWT | `/etudiant/index.html` |

## Lancer avec Eclipse et XAMPP

1. Dans le panneau de contrôle XAMPP, démarrer **MySQL**. Démarrer aussi **Apache** pour utiliser phpMyAdmin.
2. Dans Eclipse : **File > Import > Maven > Existing Maven Projects**, puis choisir ce dossier.
3. Ouvrir `GestionStagesApplication.java`, puis **Run As > Spring Boot App** (ou **Java Application**).
4. Ouvrir http://localhost:8080.

La base `stages` et ses tables sont créées au premier démarrage. Elles sont visibles dans phpMyAdmin, à l'adresse http://localhost/phpmyadmin. La configuration par défaut est celle de XAMPP : utilisateur `root`, sans mot de passe.

Pour repartir de zéro, supprimer la base `stages` dans phpMyAdmin, puis relancer l'application.

## Lancer sans MySQL

Le profil `h2` utilise une base en mémoire, effacée à chaque arrêt.

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

Dans Eclipse : **Run Configurations > Spring Boot App > Profile**, saisir `h2`.

## Lancer avec Docker

```bash
cp .env.example .env     # puis changer les valeurs
docker compose up --build
```

`docker compose down -v` arrête l'application et efface les données.

## Comptes de démonstration

Mot de passe commun : `demo1234`

| Rôle | E-mail |
|---|---|
| Administrateur | `admin@iit.tn` |
| Enseignant | `enseignant@iit.tn` |
| Étudiant | `etudiant@iit.tn` |

## Tests

`mvn test` utilise H2 : MySQL n'a pas besoin d'être démarré.

## Organisation du code

```
model/            entités JPA, validation et règles propres au stage
repository/       accès aux données avec Spring Data JPA (approche 2 du cours)
dao/              accès aux données avec EntityManager (approche 1 du cours), pour les statistiques
service/          règles de gestion et transactions
controller/web/   contrôleurs MVC (pages Thymeleaf)
controller/api/   contrôleurs REST et erreurs JSON
dto/              quatre objets utilisés uniquement par l'API REST
security/         création et vérification des jetons JWT
config/           configuration de Spring Security
exception/        erreurs métier
```

## Tester l'API avec ARC

1. Envoyer `POST http://localhost:8080/api/connexion` avec l'en-tête `Content-Type: application/json` et le corps :

   ```json
   {"email": "admin@iit.tn", "motDePasse": "demo1234"}
   ```

2. Copier la valeur de `jeton` dans la réponse.
3. Ajouter l'en-tête `Authorization: Bearer <jeton>` aux requêtes suivantes, par exemple `GET http://localhost:8080/api/entreprises`.

| Méthode | Chemin | Rôle |
|---|---|---|
| POST | `/api/connexion` | Public |
| GET | `/api/mon-profil` | Étudiant |
| GET, POST, PUT | `/api/mon-stage` | Étudiant |
| POST | `/api/mon-stage/avancements` | Étudiant |
| POST | `/api/mon-stage/livrables` | Étudiant |
| POST | `/api/mon-stage/fichiers` | Étudiant |
| DELETE | `/api/mon-stage/livrables/{id}` | Étudiant |
| GET | `/api/entreprises` | Étudiant, administrateur |
| POST | `/api/entreprises` | Administrateur |
| GET, PUT, DELETE | `/api/entreprises/{id}` | Administrateur |
| GET | `/api/stages`, `/api/stages/{id}` | Administrateur |
| GET | `/api/statistiques` | Administrateur |
