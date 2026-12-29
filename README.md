# Braise

Appli Android de musculation **au poids du corps ou avec un petit matériel** (chaise, barre de traction, haltères, kettlebell, élastique…). Les muscles travaillés rougeoient sur un mannequin, puis refroidissent en 72 h.

**Gratuite, sans abonnement, sans publicité, sans compte.** Aucune permission Internet : tes données restent sur ton téléphone.

## Installer
1. Ouvre la page [Releases](../../releases/latest) depuis ton téléphone Android (12 ou plus).
2. Télécharge `Braise.apk`, ouvre-le et autorise l'installation depuis cette source si Android le demande.

## Fonctions
- 6 questions au départ, programme adapté (jours par semaine, objectif, niveau, matériel, durée). Tu coches le matériel que tu as : rien, une chaise, une barre de traction, des haltères…
- 350 exercices en français, dont 291 avec une démonstration 3D animée (muscles travaillés en rouge).
- Séance en plein écran, minuteur de repos avec vibration, progression automatique vers des variantes plus dures.
- Échauffement guidé et une liste de cardio et d'étirements à faire à part.
- Score sur 100 et série de jours consécutifs.
- Suivi du quotidien : eau, protéines (objectif selon le poids), sommeil, pas, calories en option.
- Muscles de la semaine et récupération, vue de face et de dos.
- Corps : poids, mensurations, courbes, photos avant / après gardées sur le téléphone.
- Widget, rappel de séance, sauvegarde et restauration.
- Remise à zéro de l'appli en une touche, dans les réglages (avec confirmation).

C'est un journal de suivi, pas un avis médical.

## Autorisations
- Notifications : fin du repos et rappel de séance.
- Alarmes exactes : rappel à l'heure choisie.
- Vibration : fin du repos.
- Démarrage de l'appareil : reprogrammer les rappels après un redémarrage.
- Health Connect, en lecture seule et facultatif : pas et sommeil.
- Garder l'appareil éveillé, état du réseau, service au premier plan : ajoutées automatiquement par la bibliothèque Android des tâches en arrière-plan (WorkManager), utilisée par le widget. Elles ne donnent pas accès à Internet.

Pas d'Internet.

## Compiler
Android Studio (JDK 17 ou plus) ou en ligne de commande :

```
./gradlew assembleDebug
```

Pour une version signée, crée un fichier `signature.properties` à la racine (ignoré par git) :

```
storeFile=chemin/vers/ta-cle.jks
storePassword=...
keyAlias=...
keyPassword=...
```

puis `./gradlew assembleRelease`.

## Contact
Créé avec ❤️ par Brisco Webdesign : [contact@briscowebdesign.fr](mailto:contact@briscowebdesign.fr)

## Licence
Code : MIT (`LICENSE`). Crédits et licences tierces : `NOTICE.md`.
