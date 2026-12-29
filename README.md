# Braise

Appli Android de musculation **au poids du corps**. Les muscles travaillés rougeoient sur un mannequin, puis refroidissent en 72 h.

**Gratuite, sans abonnement, sans publicité, sans compte.** Aucune permission Internet : tes données restent sur ton téléphone.

## Installer
1. Ouvre la page [Releases](../../releases/latest) depuis ton téléphone Android (12 ou plus).
2. Télécharge `Braise.apk`, ouvre-le et autorise l'installation depuis cette source si Android le demande.

## Fonctions
- 6 questions au départ, programme adapté (jours par semaine, objectif, niveau, matériel, durée).
- Séance en plein écran, minuteur de repos avec vibration, progression automatique.
- Score sur 100 et série de jours consécutifs.
- Suivi du quotidien : eau, protéines (objectif selon le poids), sommeil, pas, calories en option.
- Muscles de la semaine et récupération, vue de face et de dos.
- Corps : poids, mensurations, courbes.
- Illustrations d'exercices et démonstrations 3D, widget, rappel de séance, sauvegarde et restauration.

C'est un journal de suivi, pas un avis médical.

## Compiler
Android Studio (JDK 17 ou plus) ou en ligne de commande :

```
./gradlew assembleDebug
```

Pour une version signée, crée un fichier `signature.properties` (ignoré par git) :

```
storeFile=chemin/vers/ta-cle.jks
storePassword=...
keyAlias=...
keyPassword=...
```

puis `./gradlew assembleRelease`.

## Licence
Code : MIT (`LICENSE`). Crédits et licences tierces : `NOTICE.md`.
