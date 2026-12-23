# Fraise Runner 3D

Jeu mobile Android de course infinie en **vraie 3D OpenGL ES 2.0**, inspiré des endless runners. Une fraise lyophilisée low-poly court sur une table en bois infinie à **5 voies** et collecte des **pièces dorées**.

## Jouer

- **Glisser à gauche ou à droite** pour changer de voie.
- **Toucher l’écran ou glisser vers le haut** pour sauter par-dessus les caisses en bois.
- **Attraper les pièces dorées** pour augmenter le score et le record local.
- **Éviter les obstacles** : la vitesse augmente progressivement avec la distance.
- Utiliser les boutons en haut pour **mettre en pause** ou **couper le son**.

La table, les veines du bois, la fraise, ses graines, ses feuilles et les pièces sont générés procéduralement. Aucun modèle 3D, texture ou moteur tiers n’est nécessaire.

## APK du runner

| Version | versionCode | APK de débogage |
| --- | ---: | --- |
| v1 | 1 | [Fraise-Runner-v1-debug.apk](apk/runner/Fraise-Runner-v1-debug.apk) |
| v2 | 2 | [Fraise-Runner-v2-debug.apk](apk/runner/Fraise-Runner-v2-debug.apk) |
| **v3 — version courante** | **3** | **[Fraise-Runner-v3-debug.apk](apk/runner/Fraise-Runner-v3-debug.apk)** |

Compatible avec **Android 6.0 (API 23) ou supérieur** et **OpenGL ES 2.0**. Les nouveaux APK sont dans `apk/runner/`. Les anciens APK du jeu de la pelle sont conservés dans `apk/` et dans l’historique Git.

Les trois versions du runner partagent le même gameplay et sont signées avec la même clé pour tester les mises à jour. Une publication de production devra utiliser un keystore de release unique, jamais des clés de débogage différentes.

## Testeur de mise à jour

À chaque lancement, l’application consulte :

`https://api.github.com/repos/VoldirFr/Fruly-game/releases/latest`

- Le tag doit avoir la forme `v1`, `v2`, `v3`, etc.
- Une version plus récente ouvre une boîte de dialogue permettant de télécharger l’APK dans le navigateur.
- Une version à jour affiche une confirmation ; une erreur réseau affiche un message non bloquant.
- L’installation reste manuelle et confirmée par l’utilisateur.

Le dépôt doit être public et les releases doivent contenir les APK en pièces jointes. Aucune clé ou aucun token GitHub n’est intégré dans l’application. Les releases ne sont pas créées automatiquement par le build. Les limites de débit de l’API GitHub non authentifiée peuvent s’appliquer. Le gameplay fonctionne hors ligne.

## Compiler les trois versions

Prérequis : JDK 17, SDK Android 35, Build-Tools 35.0.0 et OpenGL ES 2.0 pour exécuter le jeu.

```bash
export ANDROID_HOME=/chemin/vers/le/sdk-android
./scripts/build-versions.sh
```

Cette commande teste la logique du runner et le versionnage, compile `v1`, `v2` et `v3`, vérifie leurs métadonnées et leurs signatures, puis place les APK dans `apk/runner/` sans supprimer les anciens binaires.

Pour compiler uniquement la version courante :

```bash
./gradlew exportDebugApk -PfrulyVersion=v3
```

## Vérifications

```bash
./scripts/test-runner.sh
./scripts/test-versioning.sh
./gradlew clean assembleDebug lintDebug -PfrulyVersion=v3
```

Le projet utilise uniquement le SDK Android et OpenGL ES : aucune bibliothèque tierce n’est nécessaire. Seule la vérification de mise à jour utilise le réseau.
