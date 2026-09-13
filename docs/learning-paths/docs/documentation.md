# Documenter un nouveau service

## Objectif

Rendre un nouveau service XFlow visible dans le catalogue, exposer son contrat d'API et publier des TechDocs utiles depuis le même dépôt source.

## Flux de documentation

```text
Service créé
    ↓
catalog-info.yaml + mkdocs.yml + docs/index.md
    ↓
api-info.yaml facultatif + providesApis
    ↓
Emplacement enregistré pour le développement et la production
    ↓
Backstage redémarré et entité validée
    ↓
TechDocs et API relues avec le code du service
```

## 1. Créer la documentation du service

Ajouter ces fichiers dans le répertoire du service :

```text
services/xflow-example-service/
├── catalog-info.yaml
├── mkdocs.yml
└── docs/
    └── index.md
```

La page `docs/index.md` doit présenter :

- la responsabilité du service et ses limites ;
- la procédure pour l'exécuter et le tester localement ;
- ses dépendances obligatoires ;
- les **noms** des variables d'environnement, jamais leurs valeurs ;
- les pannes courantes et les contrôles de santé utiles ;
- les liens vers le contrat d'API et les services associés.

Ajouter d'autres pages Markdown lorsqu'un sujet mérite sa propre entrée de navigation. Déclarer chaque page dans `mkdocs.yml`.

## 2. Déclarer l'entité du catalogue

Créer `catalog-info.yaml` :

```yaml
apiVersion: backstage.io/v1alpha1
kind: Component
metadata:
  name: xflow-example-service
  description: Responsabilité du service
  annotations:
    backstage.io/techdocs-ref: dir:.
spec:
  type: service
  lifecycle: experimental
  owner: platform-team
  system: xflow-services
```

Utiliser le véritable groupe responsable. Conserver un nom d'entité stable et en minuscules, car il fait partie des URL et des relations Backstage.

## 3. Configurer TechDocs

Créer `mkdocs.yml` à côté de `catalog-info.yaml` :

```yaml
site_name: XFlow Example Service
nav:
  - Accueil: index.md
plugins:
  - techdocs-core
```

L'annotation `backstage.io/techdocs-ref: dir:.` indique à Backstage de construire la documentation depuis ce répertoire.

## 4. Déclarer l'API

Si le service expose une API, créer `api-info.yaml` avec une définition OpenAPI valide :

```yaml
apiVersion: backstage.io/v1alpha1
kind: API
metadata:
  name: xflow-example-api
  description: Contrat public du service d'exemple
spec:
  type: openapi
  lifecycle: experimental
  owner: platform-team
  system: xflow-services
  definition: |
    openapi: 3.0.3
    info:
      title: XFlow Example API
      version: 0.1.0
    paths: {}
```

Relier ensuite l'API au composant :

```yaml
spec:
  providesApis:
    - xflow-example-api
```

Remplacer l'objet `paths` vide par les véritables routes, règles d'authentification, paramètres, corps de requête, réponses et cas d'erreur.

## 5. Enregistrer les sources

Ajouter les emplacements de fichiers dans `docs/backstage/app-config.dev.yaml` :

```yaml
catalog:
  locations:
    - type: file
      target: /catalog/services/xflow-example-service/catalog-info.yaml
    - type: file
      target: /catalog/services/xflow-example-service/api-info.yaml
```

Ajouter les URL équivalentes du dépôt dans `docs/backstage/app-config.production.yaml`. Les emplacements de production doivent référencer la branche utilisée pour le déploiement.

## 6. Valider localement

1. Valider les fichiers YAML avant de démarrer le portail.
2. Redémarrer Backstage afin que les emplacements du catalogue soient retraités.
3. Ouvrir **Catalog** et contrôler le nom du composant, son responsable, son système et son cycle de vie.
4. Ouvrir l'onglet **Docs** et confirmer que `docs/index.md` est affiché.
5. Ouvrir **APIs** et confirmer que le contrat OpenAPI est lisible.
6. Contrôler **Dependencies** et vérifier qu'aucune entité référencée ne manque.
7. Examiner les journaux Backstage récents pour détecter les erreurs du catalogue ou de TechDocs.

## 7. Relire et maintenir

Les changements documentaires doivent faire partie de la même revue que le comportement qu'ils décrivent. Une évolution de service n'est pas terminée si son API, sa configuration, sa procédure d'exploitation ou son responsable a changé sans mise à jour de la documentation.

Avant la fusion, vérifier que :

- les exemples et commandes fonctionnent encore ;
- aucun secret ni contenu de fichier d'environnement n'est présent ;
- les définitions d'API correspondent aux routes implémentées ;
- les liens fonctionnent depuis la page TechDocs générée ;
- les emplacements du catalogue de développement et de production sont actualisés ;
- les responsables et les dépendances sont exacts.

## Parcours accéléré avec Self-service

Pour un nouveau dépôt, utiliser **Self-service → XFlow Spring Boot service**. Le modèle crée le projet Maven initial ainsi que `catalog-info.yaml`, `mkdocs.yml` et `docs/index.md`. Compléter la documentation générée et la définition de l'API avant la fusion.

## Point de contrôle

Vous pouvez ajouter un service dont la page de catalogue, les TechDocs et le contrat d'API sont visibles dans Backstage et correctement reliés au système XFlow.
