# Plateforme XFlow

Bienvenue dans la documentation destinée aux développeurs de la plateforme XFlow.

## Services

- **Auth Service** (`xflow-auth-service`)
- **Map Service** (`xflow-map-service`)
- **API Gateway** (`xflow-api-gateway`)

> Chaque service possède sa propre documentation TechDocs dans le portail Backstage, générée depuis son répertoire `docs/` et son fichier `mkdocs.yml`.

## Infrastructure

L'infrastructure est gérée avec Docker Compose et se trouve dans le répertoire `infra/`.

## Portail développeur

Le portail Backstage centralise le catalogue des composants, les contrats d'API, les TechDocs, les parcours XFlow et Self-service.

Consultez le [guide complet du portail développeur](backstage/guide-portail-developpeur.md) pour comprendre son architecture, sa configuration et la procédure de documentation d'un nouveau service.
