# Déployer BeatFlow sur Railway

Railway construit l'application à partir du `Dockerfile` à la racine du dépôt GitHub
(Angular + Spring Boot dans un seul `psm.jar`) et fournit la base MySQL.

**Coût :** à l'inscription, Railway offre un crédit unique de 5 $ (période d'essai). Ensuite, le plan
Hobby coûte 5 $/mois, avec 5 $ d'utilisation inclus (largement suffisant pour un projet de cette taille).

---

## 1. Créer le projet

1. Se connecter sur <https://railway.com> **avec son compte GitHub**.
2. **New Project** → **Deploy from GitHub repo** → choisir **`Maryem-jawedi/BeatFlow-platform`**
   (si le dépôt n'apparaît pas : *Configure GitHub App* et autoriser l'accès à ce dépôt).
3. Railway crée un service et lance un premier build. Il **va échouer au démarrage** car il n'y a pas
   encore de base de données : c'est normal, on continue.

## 2. Ajouter MySQL

1. Dans le projet : bouton **+ Create** (ou clic droit sur le fond) → **Database** → **MySQL**.
2. Un service nommé **`MySQL`** apparaît. Rien à configurer : la base `railway` est créée automatiquement.

## 3. Variables d'environnement de l'application

Cliquer sur le service de l'application (BeatFlow-platform) → onglet **Variables** → **Raw Editor**,
coller le bloc ci-dessous, puis remplacer les valeurs `changer-moi` :

```
SPRING_DATASOURCE_URL=jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
SPRING_DATASOURCE_USERNAME=${{MySQL.MYSQLUSER}}
SPRING_DATASOURCE_PASSWORD=${{MySQL.MYSQLPASSWORD}}
APP_JWT_SECRET=changer-moi
APP_ADMIN_EMAIL=admin@beatflow.tn
APP_ADMIN_PASSWORD=changer-moi
APP_UPLOADS_DIR=/app/uploads
SPRING_JPA_SHOW_SQL=false
LOGGING_LEVEL_TN_ENSI_PSM_SECURITY=INFO
```

- Les `${{MySQL.…}}` sont remplacés automatiquement par Railway avec les informations de la base
  (si le service MySQL porte un autre nom, remplacer `MySQL` par ce nom).
- **`APP_JWT_SECRET`** : une clé secrète en Base64 d'au moins 32 octets. Pour en générer une dans PowerShell :
  ```powershell
  [Convert]::ToBase64String([byte[]](1..32 | ForEach-Object { Get-Random -Maximum 256 }))
  ```
- **`APP_ADMIN_PASSWORD`** : le mot de passe du compte administrateur créé au premier démarrage.
  Ne pas garder `Admin@123` en ligne !

Cliquer sur **Deploy** (les changements de variables doivent être déployés pour s'appliquer).

## 4. Volume pour les fichiers audio

Sans volume, les fichiers audio du portail client sont **perdus à chaque redéploiement**.

1. Clic droit sur le fond du projet (ou `Ctrl+K`) → **Volume** → choisir le service de l'application.
2. **Mount path** : `/app/uploads`
3. Redéployer.

## 5. Adresse publique

Service de l'application → **Settings** → **Networking** → **Public Networking** → **Generate Domain**.

Railway donne une adresse du type `https://beatflow-platform-production.up.railway.app` :
c'est l'adresse du site, à ouvrir et à partager. Le portail client utilise cette même adresse
(`https://…up.railway.app/portail/…`).

## 6. Vérifier

- Onglet **Deployments** → **View logs** : on doit voir `Started PsmApplication` sans erreur.
- Ouvrir l'adresse publique : la page de connexion BeatFlow s'affiche.
- Se connecter avec `APP_ADMIN_EMAIL` / `APP_ADMIN_PASSWORD`.
- `https://…up.railway.app/api/clients` doit répondre `401 Authentification requise` (normal sans token).

## Mises à jour

Chaque `git push` sur `master` de BeatFlow-platform relance automatiquement le build et le déploiement
(3 à 6 minutes). Les données MySQL et les fichiers du volume sont conservés.

## Problèmes fréquents

| Symptôme dans les logs | Cause / solution |
|---|---|
| `Communications link failure` / `Unknown database` | Variables `SPRING_DATASOURCE_*` absentes ou mal recopiées ; vérifier que le service MySQL s'appelle bien `MySQL`. |
| `Public Key Retrieval is not allowed` | Il manque `allowPublicKeyRetrieval=true` dans `SPRING_DATASOURCE_URL`. |
| `WeakKeyException` / erreur sur la clé JWT | `APP_JWT_SECRET` trop court ou pas en Base64 : en générer une nouvelle (voir étape 3). |
| Le site affiche « Application failed to respond » | Le build n'est pas terminé ou l'application a planté : regarder les logs du dernier déploiement. |
| Les fichiers audio disparaissent après un déploiement | Le volume n'est pas monté sur `/app/uploads` (étape 4). |
| Les e-mails de notification ne partent pas | Normal avec le compte Mailtrap de test ; l'inscription fonctionne quand même. |
