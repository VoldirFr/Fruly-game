# Fruly Game — La pelle volante

Jeu mobile Android gratuit en orientation verticale, inspiré de Flappy Bird. Une pelle ailée traverse un décor ciel et eau, attrape des fruits et évite les colonnes d’eau animées.

## Jouer

- **Toucher l’écran** pour donner une impulsion à la pelle.
- **Attraper les fruits** : pommes, oranges, bananes et fraises augmentent le score.
- **Éviter l’eau**, le sol et le plafond. La partie se termine au premier contact.
- Utiliser les boutons en haut pour **mettre en pause** ou **couper le son**.
- Le record est sauvegardé localement sur l’appareil.

## APK prêt à installer

L’APK de débogage signé est disponible ici :

**[Télécharger Fruly-Game-1.0-debug.apk](apk/Fruly-Game-1.0-debug.apk)**

Compatible avec **Android 6.0 (API 23) ou supérieur**. Sur Android, autoriser l’installation depuis cette source si le système la bloque. Il s’agit d’un APK de débogage, pas d’un build de production signé pour le Play Store.

## Compiler

Prérequis : JDK 17, SDK Android 35 et Build-Tools 35.0.0.

```bash
export ANDROID_HOME=/chemin/vers/le/sdk-android
./gradlew exportDebugApk
```

Cette commande compile le projet et copie l’APK dans `apk/Fruly-Game-1.0-debug.apk`.

## Vérifications

```bash
./scripts/test-physics.sh
./gradlew assembleDebug lintDebug
```

Le projet utilise uniquement le SDK Android : aucune bibliothèque tierce, aucun compte et aucune connexion réseau ne sont nécessaires pour jouer.
