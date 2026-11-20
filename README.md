# BeatFlow

Gestion des clients et des projets d'une agence de production musicale.

| Dossier | Contenu |
|---|---|
| `backend/psm` | API Spring Boot 4 (Java 21+, MySQL, JWT) |
| `frontend` | Interface Angular 15 |
| `deploy` | Fichiers pour le VPS (service systemd, configuration) |

## Prérequis

- **JDK 21 ou plus récent** (`java -version`). Avec JDK 11 ou 17, le backend ne compile pas.
- **MySQL** sur `localhost:3306` (utilisateur et mot de passe dans `backend/psm/src/main/resources/application.properties`).
  La base `psm_db` est créée automatiquement.
- **Node.js** (pour le développement Angular uniquement). Angular 15 est prévu pour Node 18 ; une version plus récente fonctionne
  mais affiche un avertissement.

## Lancer en développement (2 terminaux)

```bash
# 1) API -> http://localhost:8080/api
cd backend/psm
./mvnw spring-boot:run            # Windows : .\mvnw spring-boot:run

# 2) Interface -> http://localhost:4200
cd frontend
npm install                       # la première fois seulement
npm start
```

Compte administrateur créé au premier démarrage : `admin@beatflow.tn` / `Admin@123`.
Les comptes créés via « S'inscrire » sont des **collaborateurs** (lecture + ajout, pas de modification ni de suppression).

## Studio et portail de l'artiste

- Dans **Projets**, le bouton **Studio** ouvre l'espace d'un projet : avancement (Préparation → Enregistrement → Mixage →
  Mastering → Livré), dépôt des versions audio (mp3, wav, flac...), commentaires horodatés.
- L'administrateur crée un **lien secret** pour l'artiste (`/portail/...`). Sans compte, l'artiste y suit l'avancement,
  écoute les versions, clique sur la forme d'onde pour commenter un instant précis
  (ex. *01:24 — « On peut baisser un peu la voix ici ? »*) et **approuve** la version ou **demande des modifications**.
- L'équipe marque chaque commentaire comme traité ; la page d'accueil affiche les retours en attente.
- Les fichiers audio sont stockés dans le dossier `uploads/` (configurable avec `app.uploads.dir`), pas dans MySQL.

## E-mails (Gmail)

À chaque inscription, un e-mail est envoyé à **maryem.jawedi@ensi-uma.tn** (modifiable avec `MAIL_ADMIN_TO`),
depuis un compte Gmail avec un **mot de passe d'application**.

1. Sur le compte Gmail qui enverra les e-mails : activer la **validation en deux étapes**
   (<https://myaccount.google.com/security>), puis créer un mot de passe d'application sur
   <https://myaccount.google.com/apppasswords> (nom : `BeatFlow`). Google affiche 16 lettres : les copier.
2. Dans `backend/psm`, copier `secrets.properties.example` en **`secrets.properties`** et remplir :
   ```properties
   MAIL_USERNAME=votre.compte@gmail.com
   MAIL_PASSWORD=les16lettressansespaces
   ```
   Ce fichier est ignoré par git : il ne part jamais sur GitHub.
3. Redémarrer le backend. Au moment d'une inscription, le log affiche
   `E-mail de nouvelle inscription envoyé à …` (ou la raison de l'échec).

Sur Railway : ajouter les variables `MAIL_USERNAME` et `MAIL_PASSWORD` au service de l'application
(mêmes valeurs). Sans ces deux valeurs, l'application fonctionne mais n'envoie pas d'e-mail.

Tests du backend (base H2 en mémoire, MySQL n'a pas besoin d'être démarré) :

```bash
cd backend/psm
./mvnw test
```

## Construire psm.jar (API + interface dans un seul fichier)

```bash
cd backend/psm
./mvnw clean package -Pprod       # Windows : .\mvnw clean package -Pprod
```

Résultat : `backend/psm/target/psm.jar`. Le profil `prod` télécharge lui-même Node 18 (dans `frontend/node`),
construit Angular et le place dans le jar. La première fois, cela prend plusieurs minutes.

Tester le jar en local (MySQL démarré) puis ouvrir http://localhost:8080 :

```bash
java -jar target/psm.jar
```

## Déploiement sur Railway (recommandé)

Guide pas à pas : [deploy/RAILWAY.md](deploy/RAILWAY.md). Railway construit l'image à partir du `Dockerfile`
à la racine et fournit la base MySQL.

## Déploiement sur un VPS

Sur le VPS (Ubuntu/Debian) : Java 21+ et MySQL installés.

```bash
# 1) Utilisateur et dossier dédiés
sudo useradd --system --home /opt/beatflow --shell /usr/sbin/nologin beatflow
sudo mkdir -p /opt/beatflow/uploads

# 2) Envoyer le jar et la configuration (depuis votre PC)
scp backend/psm/target/psm.jar deploy/psm.env.example deploy/psm.service  utilisateur@IP_DU_VPS:/tmp/

# 3) Sur le VPS : installer
sudo mv /tmp/psm.jar /opt/beatflow/
sudo mv /tmp/psm.env.example /opt/beatflow/psm.env
sudo nano /opt/beatflow/psm.env                 # mettre les vrais mots de passe
sudo chown -R beatflow:beatflow /opt/beatflow
sudo chmod 600 /opt/beatflow/psm.env
sudo mv /tmp/psm.service /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now psm

# 4) Vérifier
sudo systemctl status psm
sudo journalctl -u psm -f
```

L'application répond sur `http://IP_DU_VPS:8080` (penser à ouvrir le port : `sudo ufw allow 8080`).

Mise à jour : reconstruire `psm.jar`, le renvoyer avec `scp`, puis `sudo systemctl restart psm`.
