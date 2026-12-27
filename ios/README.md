# La course aux Früly pour iOS

Prototype natif SwiftUI et SceneKit pour iPhone et iPad sous iOS 16 ou plus récent. Ouvrir le dossier `Fruly.swiftpm` comme projet d’application dans Xcode sur Mac ou dans Swift Playgrounds sur iPad. Sur Mac, choisir un simulateur iPhone et lancer Run. Pour un appareil physique, sélectionner l’équipe de signature et choisir un identifiant disponible. Le projet reste à compiler et à tester sur Apple.

Le prototype propose la fraise, trois voies, le saut, la roulade, les couteaux, le batteur, les assiettes, les tartines et les pièces. Le record, le solde et le code cadeau sont locaux. Les données Android et iOS sont indépendantes.

La Surgélation protège pendant sept secondes sans projection des obstacles. La Sublimation fait voler le fruit pendant sept secondes avec des pièces, sans récompense finale. La boutique, le laboratoire, les autres personnages, les vagues, le son et les autres bonus restent à porter.

## Modèles

Les 14 maillages fournis proviennent du jeu Android. Chaque fichier contient des triangles en DEFLATE brut, avec 10 flottants little-endian par sommet (position XYZ, normale XYZ, couleur RGBA). Pour les régénérer depuis la racine du dépôt, configurer le JDK et ANDROID_HOME puis lancer `bash ios/export.sh`. Le jeu iOS charge directement les ressources incluses.

## Vérification sur appareil

Tester le lancement en portrait, les changements de voie, la roulade sous le batteur, le saut sur une tartine, le redémarrage après collision, le retour après mise en arrière-plan et la persistance du code après fermeture.
