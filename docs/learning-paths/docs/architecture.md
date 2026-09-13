# Comprendre l'architecture

## Objectif

Suivre une requête à travers la plateforme et comprendre la responsabilité de chaque composant d'exécution.

## Parcours

1. Ouvrir le système `xflow-services` dans le catalogue et examiner ses composants.
2. Lire la documentation de l'API Gateway et identifier les préfixes des routes publiques.
3. Ouvrir la page **APIs** et comparer les contrats Gateway, Auth et Map.
4. Examiner les dépendances de chaque service.
5. Repérer PostgreSQL/PostGIS, Redis, Martin, Mailpit et les services de documentation dans Docker Compose.

## Point de contrôle

Vous pouvez expliquer pourquoi la passerelle constitue le point d'entrée public, où l'authentification est effectuée et comment les données géospatiales parviennent à Martin.
