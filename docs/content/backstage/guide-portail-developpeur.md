# Guide du portail développeur XFlow

## Objectif du document

Ce document explique le fonctionnement du portail développeur XFlow basé sur Red Hat Developer Hub (RHDH) et Backstage. Il sert de référence technique et de support pour présenter la solution aux autres membres du projet.

À la fin de cette lecture, vous devez être capable d'expliquer :

- pourquoi XFlow utilise Backstage ;
- pourquoi aucun frontend Backstage personnalisé en TypeScript n'est conservé dans ce dépôt ;
- comment le catalogue, les API, TechDocs, les parcours XFlow et Self-service sont reliés ;
- comment ajouter et documenter un nouveau service ;
- ce qui diffère entre le développement local et la production ;
- quels contrôles effectuer lorsqu'une page ou une documentation ne s'affiche pas.

## Résumé à présenter en deux minutes

Le portail XFlow centralise la découverte des services, leurs responsables, leurs dépendances, leurs contrats d'API et leur documentation technique. Le projet utilise une image RHDH préconstruite et des plugins dynamiques. Nous évitons ainsi de maintenir une application frontend Backstage complète dans le monorepo.

En développement, Backstage lit directement les fichiers du dépôt monté dans le conteneur et génère TechDocs localement. En production, le portail est déployé séparément : il lit le catalogue depuis GitHub et consomme des artefacts TechDocs générés par la CI puis stockés dans un espace compatible S3.

Chaque service possède au minimum un `catalog-info.yaml`, un `mkdocs.yml` et un répertoire `docs/`. Lorsqu'il expose une API, il possède aussi un `api-info.yaml`. Les parcours d'apprentissage XFlow utilisent le même mécanisme TechDocs. Self-service permet enfin de générer la structure initiale d'un nouveau service Java 21 / Spring Boot.

## 1. Pourquoi utiliser Backstage dans XFlow ?

Dans un monorepo comportant plusieurs services et composants d'infrastructure, l'information se disperse rapidement : README, contrats OpenAPI, procédures Docker, responsabilités d'équipe et dépendances peuvent devenir difficiles à retrouver.

Backstage fournit un point d'entrée commun pour répondre à cinq questions :

1. Quels composants composent XFlow ?
2. Quelle équipe est responsable de chaque composant ?
3. Quelles API sont exposées ?
4. Où se trouve la documentation technique à jour ?
5. Comment créer un nouveau service conforme aux conventions du projet ?

Le portail ne remplace pas Git, Maven, Docker ou la documentation Markdown. Il indexe et présente ces sources de manière cohérente.

## 2. Choix d'architecture

### 2.1 Image RHDH préconstruite

Le portail repose sur une image Red Hat Developer Hub préconstruite. Le dépôt ne contient donc pas une application Backstage créée avec son ensemble habituel de fichiers React, JavaScript et TypeScript.

La personnalisation repose principalement sur :

- des fichiers YAML de configuration ;
- des entités de catalogue ;
- des documents Markdown ;
- des plugins dynamiques déjà distribués avec l'image RHDH ;
- Docker Compose pour assembler la configuration et les volumes.

Ce choix réduit la maintenance frontend tout en conservant un portail personnalisable.

### 2.2 Séparation entre développement et production

Le même socle de configuration est enrichi par une surcharge propre à chaque environnement :

```text
app-config.yaml
    ├── app-config.dev.yaml
    └── app-config.production.yaml
```

- `app-config.yaml` contient le socle partagé.
- `app-config.dev.yaml` active les comportements adaptés au poste de développement.
- `app-config.production.yaml` configure le portail autonome de production.

### 2.3 Flux général

```text
Fichiers du dépôt
  ├── catalog-info.yaml ───────► Catalogue Backstage
  ├── api-info.yaml ───────────► Page APIs
  ├── mkdocs.yml + docs/*.md ──► TechDocs
  └── Template + skeleton ─────► Self-service
                                  │
                                  ▼
                         Portail développeur XFlow
```

## 3. Organisation des fichiers

### Configuration du portail

```text
docs/backstage/
├── app-config.yaml
├── app-config.dev.yaml
├── app-config.production.yaml
├── dynamic-plugins.yaml
├── catalog-info.yaml
└── templates/
    ├── xflow-service-template.yaml
    └── skeleton/
```

### Documentation d'un service

```text
services/xflow-example-service/
├── catalog-info.yaml
├── api-info.yaml
├── mkdocs.yml
└── docs/
    └── index.md
```

### Parcours d'apprentissage

```text
docs/learning-paths/
├── catalog-info.yaml
├── mkdocs.yml
└── docs/
    ├── index.md
    ├── architecture.md
    ├── authentication.md
    ├── maps.md
    ├── documentation.md
    └── operations.md
```

## 4. Configuration partagée

Le fichier `docs/backstage/app-config.yaml` définit le comportement commun du portail.

### Application et backend

`app.baseUrl` indique l'adresse publique utilisée par le frontend. `backend.baseUrl` indique l'adresse publique du backend Backstage. Elles doivent correspondre à l'URL réellement utilisée dans le navigateur, sinon les appels internes, CORS ou redirections peuvent échouer.

Le backend écoute sur le port `7007` dans le conteneur. En développement, Docker publie ce port sur le port `3001` de la machine par défaut.

```text
Navigateur : http://localhost:3001
                       │
                       ▼
Conteneur Backstage : 0.0.0.0:7007
```

### Base de données

Backstage utilise PostgreSQL. La configuration ne contient que des références aux noms de variables d'environnement :

- `POSTGRES_HOST` ;
- `POSTGRES_PORT` ;
- `POSTGRES_USER` ;
- `POSTGRES_PASSWORD` ;
- `POSTGRES_DB`.

Le contenu des fichiers `.env` ne doit jamais être copié dans la documentation, les journaux, les tickets ou les messages.

### Types d'entités autorisés

Les règles du catalogue autorisent notamment :

- `Component` pour les services, sites et ressources documentaires ;
- `System` pour représenter XFlow dans son ensemble ;
- `API` pour les contrats OpenAPI ;
- `Resource` pour l'infrastructure ;
- `Group` et `User` pour la propriété ;
- `Template` pour Self-service.

### TechDocs local

Le socle utilise un générateur et un éditeur locaux. Les fichiers Markdown sont transformés en site puis publiés dans un répertoire temporaire du conteneur.

Cette stratégie est pratique en développement. Elle n'est pas retenue pour la production, car la génération à la demande consomme des ressources et rend le résultat dépendant de l'instance du portail.

## 5. Configuration de développement

Le fichier `docs/backstage/app-config.dev.yaml` est chargé uniquement dans l'environnement de développement.

### Authentification invitée

Le fournisseur `guest` permet d'utiliser rapidement le portail local sans installer un fournisseur d'identité complet. Cette configuration ne doit pas être utilisée en production.

### Catalogue basé sur les fichiers locaux

Les emplacements `type: file` pointent vers `/catalog`. Docker monte la racine du dépôt en lecture seule à cet emplacement dans le conteneur.

Conséquence : Backstage peut lire les fichiers du projet, mais ne peut pas les modifier depuis ce volume.

Les emplacements enregistrent :

- le système et le groupe XFlow ;
- les trois services ;
- leurs trois API ;
- l'infrastructure ;
- le portail Backstage ;
- les parcours d'apprentissage ;
- le modèle Self-service.

### GitHub facultatif en local

L'intégration GitHub peut utiliser `GITHUB_TOKEN`. Sans cette variable, le catalogue et TechDocs restent utilisables, mais une étape Self-service qui doit publier un dépôt GitHub ne peut pas aboutir.

## 6. Configuration de production

Le fichier `docs/backstage/app-config.production.yaml` prépare un portail déployé indépendamment des microservices XFlow.

### Catalogue distant

Les emplacements de type `url` ciblent les fichiers versionnés sur GitHub. Le portail de production n'a donc pas besoin de monter le monorepo local.

### Authentification GitHub

L'authentification invitée est remplacée par GitHub OAuth. Les noms de variables concernés sont :

- `AUTH_GITHUB_CLIENT_ID` ;
- `AUTH_GITHUB_CLIENT_SECRET` ;
- `GITHUB_TOKEN`.

Un résolveur d'identité devra être choisi selon la politique de comptes de l'équipe avant l'ouverture du portail aux utilisateurs.

### TechDocs externalisé

En production :

```text
Sources Markdown
      │
      ▼
Pipeline CI : génération TechDocs
      │
      ▼
Stockage compatible S3
      │
      ▼
Backstage : lecture des artefacts publiés
```

Les noms de configuration sont `TECHDOCS_S3_BUCKET` et `AWS_REGION`. Les secrets associés doivent être fournis par le mécanisme sécurisé de la plateforme de déploiement.

Cette architecture permet d'obtenir des artefacts immuables, reproductibles et indépendants du cycle de vie d'une instance Backstage.

## 7. Plugins dynamiques

Le fichier `docs/backstage/dynamic-plugins.yaml` active uniquement les fonctions nécessaires.

### Page d'accueil dynamique

Le plugin de page d'accueil expose la route `/`. La page présente :

- une recherche ;
- des liens directs vers le catalogue, les API et les documentations des services ;
- une sélection d'entités du catalogue.

Cette page est créée par configuration. Aucun composant React spécifique à XFlow n'est stocké dans le dépôt.

### TechDocs frontend

Le plugin TechDocs ajoute :

- un onglet **Docs** sur les entités disposant de l'annotation TechDocs ;
- le composant qui affiche le contenu documentaire ;
- la route absolue du lecteur `/docs/:namespace/:kind/:name/*`.

La route du lecteur est indispensable. Sans elle, l'onglet existe mais affiche l'erreur `No path for routeRef{type=absolute,id=techdocs:reader-page}`.

### TechDocs backend

Le plugin backend génère et sert les documents. Le module d'extensions TechDocs permet d'ajouter ultérieurement des fonctions comme le signalement d'un problème documentaire.

### Publication GitHub pour Self-service

Le module GitHub du Scaffolder fournit notamment l'action `publish:github`. Sans ce plugin, le modèle peut apparaître dans Self-service mais échoue au moment de publier le dépôt.

## 8. Catalogue XFlow

### Composants

Chaque service est une entité `Component` reliée :

- au système `xflow-services` ;
- au groupe propriétaire `platform-team` ;
- à sa documentation TechDocs ;
- à son API au moyen de `providesApis`.

Exemple simplifié :

```yaml
apiVersion: backstage.io/v1alpha1
kind: Component
metadata:
  name: xflow-example-service
  annotations:
    backstage.io/techdocs-ref: dir:.
spec:
  type: service
  lifecycle: experimental
  owner: platform-team
  system: xflow-services
  providesApis:
    - xflow-example-api
```

### API

Une entité `API` contient une définition OpenAPI. Backstage la rend consultable dans la page **APIs** et dans l'onglet **API** du composant associé.

Les API actuellement déclarées sont :

- `xflow-api-gateway-api` ;
- `xflow-auth-api` ;
- `xflow-map-api`.

La définition du Gateway décrit la façade et le routage public. Les définitions Auth et Map décrivent les opérations propres à leurs services.

### Relations

Les relations ne sont pas seulement visuelles. Elles permettent de naviguer depuis un service vers :

- son propriétaire ;
- son système ;
- son API ;
- ses dépendances ;
- sa documentation.

Une référence vers une entité absente produit un avertissement dans le catalogue. Toute relation ajoutée doit donc être accompagnée de l'enregistrement de l'entité correspondante.

## 9. TechDocs

### Rôle des fichiers

- `catalog-info.yaml` associe la documentation à une entité.
- `mkdocs.yml` définit le nom du site et sa navigation.
- `docs/index.md` constitue la page d'accueil.
- Les autres fichiers `docs/*.md` constituent les chapitres.

### Cycle de génération local

```text
Ouverture de l'onglet Docs
        │
        ▼
Lecture de backstage.io/techdocs-ref
        │
        ▼
Chargement de mkdocs.yml et docs/*.md
        │
        ▼
Génération MkDocs dans le conteneur
        │
        ▼
Publication temporaire puis affichage
```

Après un changement de navigation ou l'ajout d'une page, un ancien artefact peut rester en cache. La recréation du seul conteneur Backstage force la régénération sans supprimer PostgreSQL ni les données des autres services.

### Contenu attendu pour un service

Une documentation de service utile répond au minimum aux questions suivantes :

- À quoi sert le service ?
- Quelles sont ses responsabilités et ses limites ?
- Comment le démarrer et le tester ?
- De quels composants dépend-il ?
- Quels noms de variables d'environnement utilise-t-il ?
- Quels contrôles de santé expose-t-il ?
- Quels sont les incidents courants et les premières vérifications ?
- Où consulter son contrat d'API ?

## 10. Parcours XFlow

L'entrée **Parcours XFlow** du menu pointe vers une entité documentaire TechDocs dédiée : `xflow-learning-paths`.

Les parcours sont en français et couvrent :

1. l'architecture ;
2. l'authentification et la sécurité ;
3. la cartographie et PostGIS ;
4. la documentation d'un nouveau service ;
5. l'exécution et l'exploitation de XFlow.

Ce choix remplace les parcours génériques de Red Hat par un contenu directement lié au projet. L'entrée de menu conserve l'icône standard mais redirige vers la documentation XFlow.

## 11. Self-service

Le modèle `xflow-spring-boot-service` initialise un dépôt de service avec :

- Java 21 ;
- Spring Boot 3.4 ;
- Maven ;
- Actuator ;
- un `catalog-info.yaml` ;
- un `mkdocs.yml` ;
- une page `docs/index.md`.

Le flux du modèle est :

```text
Saisie du nom, de la description, du propriétaire et du dépôt
        │
        ▼
Génération des fichiers depuis templates/skeleton
        │
        ▼
Publication du dépôt GitHub
        │
        ▼
Enregistrement du catalog-info.yaml dans Backstage
```

Le modèle accélère l'initialisation mais ne remplace pas la conception. L'équipe doit encore compléter les dépendances, la sécurité, les tests, l'API réelle et la documentation opérationnelle.

## 12. Ajouter et documenter un nouveau service

### Étape 1 — Créer les fichiers minimaux

Dans le répertoire du service, créer :

```text
catalog-info.yaml
mkdocs.yml
docs/index.md
```

### Étape 2 — Déclarer l'API si nécessaire

Créer `api-info.yaml`, puis ajouter son nom dans `spec.providesApis` du composant.

### Étape 3 — Enregistrer les emplacements

- En développement : ajouter les chemins locaux dans `app-config.dev.yaml`.
- En production : ajouter les URL GitHub correspondantes dans `app-config.production.yaml`.

### Étape 4 — Valider

1. Vérifier la syntaxe YAML.
2. Redémarrer Backstage.
3. Vérifier l'entité dans **Catalog**.
4. Vérifier le rendu de `docs/index.md` dans **Docs**.
5. Vérifier le contrat dans **APIs**.
6. Vérifier le propriétaire, le système et les dépendances.
7. Examiner les erreurs de traitement du catalogue et de TechDocs.

### Étape 5 — Maintenir

Toute modification portant sur une route, une dépendance, une variable de configuration, une procédure d'exploitation ou un propriétaire doit entraîner une vérification de la documentation correspondante.

## 13. Diagnostic rapide

### La racine du portail affiche une erreur ou une page introuvable

Vérifier que la route `/` de la page d'accueil dynamique est active et que le plugin Home a bien été chargé.

### Le catalogue ne contient pas une entité

Vérifier :

1. que le fichier existe ;
2. qu'il est référencé dans la configuration de l'environnement ;
3. que son type est autorisé par `catalog.rules` ;
4. que sa syntaxe YAML est valide ;
5. que le chemin est visible depuis `/catalog` dans le conteneur.

### Une relation pointe vers une entité absente

Comparer la référence utilisée dans `owner`, `system`, `dependsOn`, `providesApis` ou `consumesApis` avec le nom et le namespace réels de l'entité cible.

### L'onglet Docs n'existe pas

Vérifier l'annotation :

```yaml
metadata:
  annotations:
    backstage.io/techdocs-ref: dir:.
```

### L'onglet Docs affiche une erreur de route

Vérifier que `dynamic-plugins.yaml` déclare `TechDocsReaderPage` sur `/docs/:namespace/:kind/:name/*`.

### Une nouvelle page Markdown n'apparaît pas

Vérifier qu'elle est déclarée dans `mkdocs.yml`, puis forcer la régénération de l'artefact TechDocs local en recréant uniquement Backstage.

### Self-service apparaît mais la publication échoue

Vérifier :

- que le plugin GitHub du Scaffolder est chargé ;
- que l'intégration GitHub est configurée ;
- que `GITHUB_TOKEN` est disponible dans l'environnement du conteneur ;
- que le jeton possède les permissions nécessaires sur la destination choisie.

## 14. Sécurité et bonnes pratiques

- Ne jamais lire, afficher, journaliser ou documenter le contenu des fichiers `.env`.
- Ne documenter que les noms des variables nécessaires.
- Ne jamais intégrer de secret dans un fichier YAML versionné.
- Désactiver l'authentification invitée en production.
- Utiliser un fournisseur d'identité et un résolveur adaptés à l'organisation.
- Limiter les droits du jeton GitHub au strict nécessaire.
- Générer les TechDocs de production dans une CI contrôlée.
- Relire les contrats OpenAPI avec le code qu'ils décrivent.
- Conserver des responsables et relations de catalogue exacts.
- Traiter la documentation comme une partie du changement applicatif, pas comme une tâche différée.

## 15. Limites actuelles et prochaines étapes

La configuration actuelle fournit une base fonctionnelle. Avant un déploiement de production complet, il faudra notamment :

- finaliser le résolveur d'identité GitHub ou choisir l'IdP de l'équipe ;
- mettre en place le pipeline de génération et de publication TechDocs ;
- créer et sécuriser le stockage compatible S3 ;
- définir la stratégie d'accès au portail ;
- enrichir les schémas OpenAPI avec les modèles de requête et de réponse réels ;
- ajouter les nouveaux services au catalogue au fur et à mesure de leur création ;
- définir la gouvernance de revue et d'obsolescence de la documentation.

## 16. Trame de présentation à l'équipe

Pour expliquer le portail lors d'une démonstration, suivre cet ordre :

1. **Le problème** — Les informations d'un monorepo multi-services sont dispersées.
2. **La solution** — Backstage offre une vue centrale du système, des services, des API et de la documentation.
3. **Le choix technique** — Une image RHDH et des plugins dynamiques évitent un frontend TypeScript à maintenir.
4. **Le catalogue** — Montrer un service, son responsable, son système et ses relations.
5. **Les API** — Ouvrir une définition et expliquer le lien `providesApis`.
6. **TechDocs** — Ouvrir l'onglet Docs et montrer que le Markdown du dépôt devient une documentation navigable.
7. **Parcours XFlow** — Montrer l'onboarding et le guide de documentation d'un service.
8. **Self-service** — Présenter la génération standardisée d'un nouveau service.
9. **Développement contre production** — Fichiers locaux et génération locale d'un côté, GitHub et artefacts externes de l'autre.
10. **Responsabilité collective** — La documentation évolue avec le code et fait partie de la revue.

## 17. Questions fréquentes

### Pourquoi ne pas avoir généré une application Backstage complète ?

Parce que le besoin actuel est couvert par l'image RHDH, les plugins dynamiques et la configuration. Une application personnalisée ajouterait un projet Node/React/TypeScript à construire, sécuriser et maintenir.

### Peut-on ajouter un frontend personnalisé plus tard ?

Oui. Ce choix reste possible si une exigence ne peut pas être satisfaite par la configuration ou les plugins dynamiques. Il devra alors être justifié par un besoin fonctionnel clair.

### Où se trouve réellement le contenu affiché dans Docs ?

Dans les fichiers Markdown du répertoire `docs/` associé à chaque entité. `mkdocs.yml` contrôle la navigation et `catalog-info.yaml` relie le contenu à Backstage.

### Les parcours XFlow sont-ils fournis par Red Hat ?

Non. Ils sont spécifiques au projet et versionnés dans `docs/learning-paths`. L'entrée standard du menu a été redirigée vers cette entité TechDocs.

### Pourquoi les configurations de catalogue sont-elles dupliquées entre développement et production ?

La liste logique est la même, mais la source change : chemins de fichiers montés localement en développement, URL GitHub en production.

### Pourquoi TechDocs est-il généré différemment en production ?

La génération en CI produit des artefacts reproductibles, réduit la charge du portail et évite de dépendre du stockage temporaire d'un conteneur.

## Conclusion

Le portail développeur XFlow est une couche de découverte et de standardisation placée au-dessus du monorepo. Sa valeur vient moins de l'interface elle-même que de la qualité des métadonnées, des contrats et des documents maintenus par l'équipe.

Le principe central à retenir est simple :

> Chaque service doit être identifiable, attribué à un responsable, relié au système XFlow, documenté et, lorsqu'il expose une interface, associé à un contrat d'API vérifiable.
