# LogicMind

Application Android de jeux de logique et de puzzles, developpee individuellement en Java avec des interfaces XML dans Android Studio.

## Repartition en quatre lots

Les quatre personnes ci-dessous representent des lots de travail. Une seule personne realise les quatre lots, l'un apres l'autre, en gardant une responsabilite claire pour chaque fonctionnalite.

| Membre / lot | Fonctionnalite | Taches a realiser |
| --- | --- | --- |
| Personne 1 - F1 | Accueil et choix du jeu | Saisie du pseudo, selection du jeu, choix de la difficulte, menu d'options, affichage des regles et navigation entre les activites. |
| Personne 2 - F2 | Partie de puzzle | Developpement de la logique du puzzle, affichage de la grille, gestion des deplacements, chronometre, compteur de coups, indices et fin de partie. |
| Personne 3 - F3 | Meilleurs scores | Enregistrement des resultats, classement, tri et filtres par jeu et difficulte, detail d'un score et menu contextuel. |
| Personne 4 - F4 | Defi du jour | Generation du defi quotidien, choix de la date, historique des defis, rappels et suivi des defis reussis. |

## Avancement

- **F1 - Partiel :** pseudo local, choix du mode, difficulte, regles, options et navigation. Un seul type de puzzle est disponible; ajouter d'autres jeux necessitera de completer le selecteur.
- **F2 - Implemente :** puzzle coulissant 3 x 3, 4 x 4 ou 5 x 5, deplacements legaux, chronometre, compteur de coups, indice et fin de partie.
- **F3 - Implemente :** scores locaux, classement, filtres par jeu et difficulte, tri par score ou date, details et suppression via menu contextuel.
- **F4 - Implemente :** defi determine par date, choix de date, historique des reussites, rappels et enregistrement des defis reussis.
- **Integration :** les quatre lots utilisent le meme profil et le meme classement. La compilation et un parcours sur emulateur restent a faire.

## Technologies

- Java
- XML Android Views
- SQLite (`SQLiteOpenHelper`, base locale `logicmind.db`)
- Android Studio
- Git et GitHub

## Organisation du code

- `LogicMindDatabaseHelper` : base de donnees SQLite locale (`scores`, `challenge_history`, `player_profile`).
- `MainActivity` : accueil et navigation (F1).
- `GameActivity` : partie de puzzle (F2).
- `ScoresActivity` et `ScoreRepository` : classement et sauvegarde des scores (F3).
- `DailyChallengeActivity`, `ChallengeHistoryActivity` et `DailyChallengeRepository` : defi quotidien et historique (F4).
- `ReminderReceiver` et `ReminderBootReceiver` : notifications du defi (F4).

## Methode de travail en solo

1. Traiter un lot a la fois, dans l'ordre F1, F2, F3 puis F4.
2. Garder les fichiers propres a chaque fonctionnalite dans ses activites et classes associees.
3. Apres chaque lot, compiler et essayer le parcours concerne avant de passer au suivant.
4. Integrer les lots dans `main` apres verification.

## Installation

1. Cloner le depot.
2. Ouvrir le projet dans Android Studio.
3. Attendre la synchronisation Gradle.
4. Lancer l'application sur un telephone Android ou un emulateur.
