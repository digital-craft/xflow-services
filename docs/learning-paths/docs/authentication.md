# Authentification et sécurité

## Objectif

Comprendre les flux d'identité XFlow et les frontières qui doivent rester protégées.

## Parcours

1. Ouvrir la définition `xflow-auth-api` depuis la page **APIs**.
2. Comparer les flux de connexion standard, opérateur et anonyme.
3. Identifier les responsabilités liées au renouvellement des jetons et à la déconnexion.
4. Examiner les routes protégées du profil, des opérateurs et de l'audit.
5. Suivre la manière dont la passerelle transmet les routes d'authentification et d'utilisateur.

## Liste de contrôle de sécurité

- Ne pas exposer les identifiants, les jetons d'accès ni le contenu des fichiers d'environnement.
- Valider séparément l'authentification et l'autorisation.
- Ne conserver dans les événements d'audit aucun secret ni donnée personnelle inutile.
- Privilégier des jetons d'accès de courte durée et une rotation contrôlée des jetons de renouvellement.

## Point de contrôle

Vous pouvez décrire une séquence complète allant de la connexion à la déconnexion et identifier les opérations nécessitant un jeton Bearer.
