# xflow-services
XFlow meets this need by digitizing the field and exposing a real-time demographic monitoring layer, accessible to administrators and operational teams

## Documentation

La documentation de la plateforme XFlow est gérée via **Spotify Backstage** et **MkDocs**.

- **Portail Développeur (Backstage)** : accessible sur `http://localhost:7007` (après `make dev`).
- **Documentation Technique (MkDocs)** : accessible sur `http://localhost:5000` (après `make dev`).

### Configuration Backstage / RHDH

Le portail local utilise l'image précompilée **Red Hat Developer Hub 1.10.3**,
verrouillée par digest. Catalog et TechDocs sont activés comme plugins dynamiques :
aucun frontend JavaScript ou TypeScript n'est maintenu dans ce dépôt.

La configuration est fournie au runtime par couches :

| Fichier | Rôle |
|---|---|
| `docs/backstage/app-config.yaml` | Base, pilotée par variables d'environnement (`BACKSTAGE_BASE_URL`, `POSTGRES_*`, `GITHUB_TOKEN`) |
| `docs/backstage/app-config.dev.yaml` | Overlay dev : auth `guest`, CSP permissif, catalogue local (`/catalog`) — monté par `docker-compose.dev.yml` |
| `docs/backstage/app-config.production.yaml` | Overlay prod : URL publique, OAuth GitHub, catalogue via URLs GitHub |
| `docs/backstage/dynamic-plugins.yaml` | Plugins dynamiques minimaux : TechDocs frontend, backend et addons |

En développement, Docker initialise les plugins puis monte la base et l'overlay
local. En production, le portail est un déploiement indépendant et le profil
Compose `developer-portal` sert uniquement à vérifier son overlay. TechDocs est
alors généré par la CI et lu depuis un stockage objet S3.

Pour savoir comment documenter un nouveau service, consultez la section dédiée dans le [Guide de Contribution](CONTRIBUTING.md#5-documentation-strategy--backstage--techdocs).
