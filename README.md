# Fruly Game — La pelle volante

Jeu mobile Android gratuit en orientation verticale, inspiré de Flappy Bird. Une pelle ailée traverse un décor ciel et eau, attrape des fruits et évite les colonnes d’eau animées.

## Jouer

- **Toucher l’écran** pour donner une impulsion à la pelle.
- **Attraper les fruits** : pommes, oranges, bananes et fraises augmentent le score.
- **Éviter l’eau**, le sol et le plafond. La partie se termine au premier contact.
- Utiliser les boutons en haut pour **mettre en pause** ou **couper le son**.
- Le record est sauvegardé localement sur l’appareil.

## APK disponibles

Les trois versions partagent le même gameplay ; leur numéro permet de tester le mécanisme de mise à jour.

| Version | versionCode | APK de débogage |
| --- | ---: | --- |
| v1 | 1 | [Fruly-Game-v1-debug.apk](apk/Fruly-Game-v1-debug.apk) |
| v2 | 2 | [Fruly-Game-v2-debug.apk](apk/Fruly-Game-v2-debug.apk) |
| **v3 — version courante** | **3** | **[Fruly-Game-v3-debug.apk](apk/Fruly-Game-v3-debug.apk)** |

Compatible avec **Android 6.0 (API 23) ou supérieur**. Sur Android, autoriser l’installation depuis cette source si le système la bloque. Il s’agit d’APK de débogage, pas de builds de production signés pour le Play Store.

Pour installer une version par-dessus une autre, tous les APK doivent être signés avec la même clé. Le script de build vérifie cette contrainte. Une publication de production devra utiliser le même keystore de release, jamais des clés de débogage différentes.

## Testeur de mise à jour

À chaque lancement, l’application consulte :

`https://api.github.com/repos/VoldirFr/Fruly-game/releases/latest`

- Le tag de la release doit avoir la forme `v1`, `v2`, `v3`, etc.
- Si son numéro est supérieur au `versionCode` installé, une boîte de dialogue propose d’ouvrir le téléchargement dans le navigateur.
- Si la version installée est à jour, un message de confirmation apparaît.
- En cas de réseau indisponible ou de release inaccessible, un message d’erreur non bloquant apparaît et le jeu reste utilisable.
- L’installation reste manuelle et confirmée par l’utilisateur ; l’app ne télécharge ni n’installe d’APK silencieusement.

**Condition de fonctionnement :** le dépôt GitHub doit être public et les releases doivent contenir les APK en pièces jointes. Aucune clé ou aucun token GitHub n’est intégré dans l’application. La release publiée en dernier doit être `v3` pour que `/releases/latest` renvoie la version courante. Les limites de débit de l’API GitHub non authentifiée peuvent s’appliquer. Le gameplay lui-même fonctionne hors ligne.

## Compiler les trois versions

Prérequis : JDK 17, SDK Android 35 et Build-Tools 35.0.0.

```bash
export ANDROID_HOME=/chemin/vers/le/sdk-android
./scripts/build-versions.sh
```

Cette commande exécute les tests de version, compile `v1`, `v2` et `v3`, vérifie leurs métadonnées et leurs signatures, puis place les trois APK dans `apk/`.

Pour compiler uniquement la version courante :

```bash
./gradlew exportDebugApk -PfrulyVersion=v3
```

Pour utiliser temporairement un autre endpoint de test :

```bash
./gradlew assembleDebug -PfrulyVersion=v3 -PfrulyUpdateUrl=https://example.com/releases/latest
```

## Vérifications

```bash
./scripts/test-physics.sh
./scripts/test-versioning.sh
./gradlew clean assembleDebug lintDebug -PfrulyVersion=v3
```

Le projet utilise uniquement le SDK Android : aucune bibliothèque tierce n’est nécessaire. Seule la vérification de mise à jour utilise le réseau.
