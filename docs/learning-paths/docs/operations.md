# Exécuter et exploiter XFlow

## Objectif

Démarrer l'environnement local, retrouver chaque service et effectuer un diagnostic de premier niveau.

## Parcours

1. Démarrer l'environnement de développement avec le Makefile du projet.
2. Utiliser les URL affichées pour ouvrir Backstage, MkDocs, Martin et Mailpit.
3. Vérifier l'état des conteneurs avant d'analyser le comportement applicatif.
4. Utiliser Backstage pour retrouver le responsable, l'API et les TechDocs du service en échec.
5. Arrêter proprement l'environnement lorsque la session est terminée.

## Diagnostic de premier niveau

- Confirmer que le conteneur attendu fonctionne et qu'il est sain.
- Confirmer que le port exposé correspond à la configuration de développement.
- Examiner uniquement les journaux récents et pertinents.
- Vérifier les services dépendants avant de modifier le code applicatif.
- Ne jamais afficher ni copier le contenu des fichiers d'environnement dans les journaux ou les tickets.

## Point de contrôle

Vous pouvez démarrer XFlow, accéder à chaque interface destinée aux développeurs et identifier le bon responsable ainsi que la documentation appropriée lorsqu'un service échoue.
