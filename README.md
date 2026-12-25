# Fraise Runner 3D

Jeu mobile Android de course infinie en **vraie 3D OpenGL ES 2.0**, inspiré des endless runners. Un fruit lyophilisé aux formes organiques arrondies court sur une table en bois infinie à **5 voies** et collecte des **pièces dorées**. Plusieurs personnages expressifs à débloquer et à sélectionner sont disponibles.

## Accueil et profil

- Au premier lancement, ou si aucun pseudo n’est enregistré, l’application demande un **pseudo de 1 à 20 caractères** avant d’afficher l’accueil.
- Le menu d’accueil propose **Jouer**, **Boutique**, **Laboratoire** et **Tutoriel**, ainsi qu’un **engrenage de paramètres**. Le bouton Tutoriel ouvre les contrôles dans un écran dédié.
- Un bouton **cintre** placé à côté de **Jouer** ouvre **Mes skins**. Le nom du personnage sélectionné est affiché sur l’accueil.
- Le skin sélectionné et le verre plein sont visibles dans la scène 3D derrière les boutons, à travers une surcouche translucide. **Jouer** retire le menu et lance immédiatement l’animation du verre, sans toucher supplémentaire et sans recréer le renderer.
- Le pseudo, le compteur de pièces et le record sont affichés sur l’accueil et partagés avec le jeu grâce à `PlayerProfile`.
- Les paramètres permettent de modifier le pseudo, de couper ou réactiver le son et d’**entrer un code de 8 caractères maximum**.
- La **Boutique** et le **Laboratoire** affichent quatre cases par ligne, avec défilement vertical. Le solde et la flèche vers le menu restent visibles. Chaque case affiche un aperçu 3D, un nom court et le prix ou la mention « Possédé ».
- Toucher une case ouvre sa fiche par-dessus la grille. Le bouton **Retour**, un toucher extérieur ou le retour Android ferment la fiche sans quitter la grille. Un achat réussi met à jour le solde et ferme la fiche. Si le défi est incomplet ou le solde insuffisant, la fiche explique ce qui manque.
- Les changements de menu utilisent un fondu de 210 ms. L’accueil dégage le centre pour laisser voir le personnage.
- Le retour Android ramène du jeu ou des écrans secondaires vers l’accueil.

## Boutique et skins

- La **Fraise lyophilisée** est le skin gratuit par défaut. Les profils créés avant les skins la conservent automatiquement, sans migration ni perte des pièces.
- Le **Kiwi lyophilisé** s’achète dans la Boutique pour **100 pièces**. Son modèle est une rondelle vert pâle avec bord brun, cœur crème et graines sombres en couronne sur les deux faces.
- Le **Fruit de la passion lyophilisé** se débloque avec le code **`thankyou`** dans **Paramètres → Entrer un code**. Il prend la forme d’un **cube jaune aux arrondis doux**, à graines sombres, inspiré des dés de fruit de la passion lyophilisé. Le code est insensible à la casse et le déblocage est persistant.
- Le **Fruit du dragon rouge lyophilisé** peut être acheté après une partie d’**au moins 1000 pas**, enregistrée dans le record du joueur. Il coûte ensuite **5000 pièces**. Son modèle est un fruit magenta arrondi, mat et poreux, avec des écailles souples et des graines noires.
- **Mes skins** présente un aperçu **3D en rotation et légèrement incliné**. Seuls les personnages possédés peuvent être sélectionnés ; les autres affichent leur condition de déblocage. Le choix est sauvegardé et utilisé dans le menu comme pendant la course, sans modifier la hitbox ni les mécaniques.
- Les achats déduisent le prix du solde persistant et empêchent tout double achat. Le fruit du dragon reste verrouillé même avec 5000 pièces tant que le record est inférieur à 1000 pas.

## Rendu 3D et animation

- Les six fruits ont des volumes sculptés, des pores mats et un éclairage cartoon. Ils courent sans accessoires. La rondelle de banane et le quartier de mangue sont accessibles dès la première partie et sur les profils existants.
- Les six personnages ont des **yeux avec clignement**, un regard qui suit les changements de voie, des sourcils et des joues. Les trois cubes de passion ont chacun leur visage et rebondissent en cascade à chaque appui.
- La course anime des **bras courbes et des jambes à deux segments**, avec genoux, coudes, mains et pieds articulés. Les balanciers sont opposés, les appuis se succèdent et le corps rebondit avec une légère compression et un étirement.
- Les sauts étirent le personnage selon sa vitesse verticale et replient ses membres. Les changements de voie inclinent le corps, tandis qu’une **ombre portée douce** reste au sol et s’atténue avec la hauteur.
- Les pièces sont biseautées et animées en rotation avec une inclinaison variable. Le gobelet de Matcha flotte et pivote doucement, les mousses sont arrondies et les couleurs de l’eau et des tsunamis sont interpolées par sommet.
- Les meubles, poignées, salières, poivrières et fourchettes utilisent des arêtes adoucies. Ces améliorations sont **uniquement visuelles** : hitbox, collisions, prix, scores et mécaniques de jeu sont inchangés.

## Jouer

- **Glisser à gauche ou à droite** pour changer de voie.
- **Glisser vers le haut** déclenche le saut dès le mouvement, sans attendre de lever le doigt.
- **Maintenir le glissement vers le haut** réduit la gravité pendant la charge et permet un saut environ deux fois plus haut.
- **Toucher l’écran** reste une alternative pour effectuer un saut simple.
- **Glisser vers le bas en l’air** provoque une descente très rapide au sol. **Glisser vers le bas au sol** déclenche une roulade basse pour passer sous les fourchettes.
- Le **score correspond au nombre de pas** parcourus ; le record local conserve le meilleur nombre de pas.
- **Attraper les pièces dorées** les ajoute immédiatement au compte persistant du joueur, sans augmenter le score. Leur densité dans le niveau est divisée par environ trois. Une **pièce verte** vaut **3 pièces d’or**.
- Les pièces basses restent ramassables au sol. Les pièces de saut sont relevées à **1,95/2,15** et chaque skin utilise la même **hitbox 3D réduite**, testée par vecteurs entre le centre de la pièce et le point le plus proche de sa boîte : les anciennes hauteurs `1,20/1,55` ne sont plus ramassables sans sauter.
- Des **arcs de 7 pièces** apparaissent sur une voie libre, avec une courbe de **3,35 à 3,95** d’altitude. Un saut simple ou une charge courte ne suffit pas : il faut **maintenir le glissement vers le haut** pour suivre toute la courbe et ramasser les sept pièces.
- La vitesse du joueur augmente de **0,05 toutes les 10 secondes**, en plus de la progression liée à la distance.
- Utiliser les boutons en haut pour **mettre en pause** ou **couper le son**.
- À la fin d’une partie, choisir explicitement **Rejouer** ou **Menu principal** ; toucher ailleurs sur l’écran ne relance plus la partie.

La table, les veines du bois, les fruits, leurs graines, leurs détails et les pièces sont générés procéduralement. Aucun modèle 3D, texture ou moteur tiers n’est nécessaire.

## Obstacles et vagues

- Les caisses sont remplacées par des **salières** au corps clair et au capuchon perforé, des **poivrières** sombres et des **verres d’eau transparents**.
- Deux **fourchettes croisées** peuvent occuper trois voies avec leurs dents vers le haut. Chaque fourchette est modélisée individuellement avec manche, col, tête et quatre dents, puis deux instances sont croisées à **±32°** avec un pivot commun et des profondeurs séparées. Il faut être sur leur **voie centrale et faire une roulade** pour passer dessous ; le saut ne permet de les franchir sur aucune voie.
- Une **vague basse sur les cinq voies** arrive parfois de face : il faut la franchir avec un saut.
- Une **vague géante sur trois voies consécutives** ne peut pas être sautée, même avec une charge maximale : il faut rejoindre l’une des deux voies libres.
- Les vagues sont modélisées en **tsunamis** avec face inclinée, crête recourbée vers le joueur, lèvre écumeuse et projections. Elles apparaissent au loin dans le sens de la course, puis avancent **vers le joueur et la caméra**, à contre-sens de la fuite. Elles ne détruisent que les objets qui chevauchent **les voies impactées** ; les autres voies sont préservées, y compris lors du spawn.
- `RunnerGame.MotionSpeed` paramètre **trois vitesses non nulles** : lent `×1,15`, normal `×1,30` et rapide `×1,50`. Chaque tsunami en tire une aléatoirement au spawn ; l’avertissement s’adapte à cette vitesse.
- L’interface affiche **SAUTE !** ou **CHANGE DE VOIE !** lorsqu’une vague approche.

## Cuisine, poursuite et intro

- Le bois utilise une palette neutre et universelle, avec des tons clairs peu saturés.
- Une **grande cuisine fixe, immobile et colorée** sert de fond : sol bleu, murs jaunes, placards turquoise et terracotta, plans dorés, carrelage corail, bocaux colorés, fenêtre, réfrigérateur, cuisinière, foyers et hotte. Elle n’est plus régénérée avec la distance et utilise son propre repère caméra ; seule la table et les éléments du jeu défilent.
- Le **plan de travail forme un anneau continu** sur les côtés et au fond. Des placards bas avec portes et poignées soutiennent les plans, et des placards hauts continus sont installés au-dessus. Les murs, le plafond et les poteaux des quatre coins se rejoignent sans modules isolés.
- Le brouillard utilise maintenant la **distance monde** et reste léger uniquement au loin. Le fond bleu-vert et le plafond évitent l’ancien rendu blanc et pâle qui touchait toute la scène.
- Dès le clic sur **Jouer**, la caméra part devant la fraise, puis pivote derrière elle pour révéler le sens de la course. La caméra de jeu est maintenant plus basse et plus proche (**y=4,2, z=9,4** au lieu de **4,8/10,5**), avec les mêmes paramètres partagés par l’intro et la cuisine fixe.
- Un verre placé derrière la fraise bascule sans traverser la table. Un filet d’eau apparaît, puis une nappe transparente avec vagues et écume avance sur le bois.
- Pendant la partie, l’eau reste derrière la fraise, suit ses changements de voie et anime des vagues dans le bas de l’écran. À la fin, elle submerge la table.
- Aucun filtre ni tutoriel automatique n’est affiché pendant le lancement ou la partie. Les contrôles sont uniquement disponibles via le bouton **Tutoriel** du menu principal.

La demi-fraise présente une coupe rouge au cœur pâle, mais avec une surface mate et irrégulière, des pores, des zones pâles, des akènes jaune pâle et des miettes rouges/roses. Cet aspect sec, poreux et friable suit l’apparence réelle des fraises lyophilisées plutôt que l’aspect brillant d’une fraise fraîche.

## Gobelet de Matcha

- Dans le **Laboratoire**, le **Gobelet de Matcha** coûte **30 pièces** et protège le joueur en course.
- Après l’achat, l’objet est sauvegardé dans le profil, la fiche indique **Possédé**, et le gobelet peut parfois apparaître dans une voie libre.
- Le ramassage est modélisé comme un **gobelet à emporter** blanc avec couvercle et un **rond vert uni** à la place du logo.
- Le ramassage active une jauge de **10 secondes** et une traînée de **bulles vertes** qui éclatent. Le HUD affiche le temps restant.
- Le prochain **obstacle fixe** touché disparaît et consomme l’effet. Sans Matcha, les collisions conservent leur comportement normal.
- Au contact d’une **vague**, celle-ci devient verte et repart dans la direction opposée pendant **3 secondes**, à **1,2× la vitesse actuelle du joueur**. Elle détruit les obstacles, les autres vagues et les ramassages sur sa trajectoire, et laisse des **pièces vertes** à la place des obstacles détruits. La jauge Matcha n’est pas consommée par ce renvoi.

## APK du runner

| Version | versionCode | APK de débogage |
| --- | ---: | --- |
| v1 | 1 | [Fraise-Runner-v1-debug.apk](apk/runner/Fraise-Runner-v1-debug.apk) |
| v2 | 2 | [Fraise-Runner-v2-debug.apk](apk/runner/Fraise-Runner-v2-debug.apk) |
| v3 | 3 | [Fraise-Runner-v3-debug.apk](apk/runner/Fraise-Runner-v3-debug.apk) |
| v4 | 4 | [Fraise-Runner-v4-debug.apk](apk/runner/Fraise-Runner-v4-debug.apk) |
| v5 | 5 | [Fraise-Runner-v5-debug.apk](apk/runner/Fraise-Runner-v5-debug.apk) |
| v6 | 6 | [Fraise-Runner-v6-debug.apk](apk/runner/Fraise-Runner-v6-debug.apk) |
| v7 | 7 | [Fraise-Runner-v7-debug.apk](apk/runner/Fraise-Runner-v7-debug.apk) |
| v8 | 8 | [Fraise-Runner-v8-debug.apk](apk/runner/Fraise-Runner-v8-debug.apk) |
| v9 | 9 | [Fraise-Runner-v9-debug.apk](apk/runner/Fraise-Runner-v9-debug.apk) |
| v10 | 10 | [Fraise-Runner-v10-debug.apk](apk/runner/Fraise-Runner-v10-debug.apk) |
| v11 | 11 | [Fraise-Runner-v11-debug.apk](apk/runner/Fraise-Runner-v11-debug.apk) |
| v12 | 12 | [Fraise-Runner-v12-debug.apk](apk/runner/Fraise-Runner-v12-debug.apk) |
| v13 | 13 | [Fraise-Runner-v13-debug.apk](apk/runner/Fraise-Runner-v13-debug.apk) |
| v14 | 14 | [Fraise-Runner-v14-debug.apk](apk/runner/Fraise-Runner-v14-debug.apk) |
| v15 | 15 | [Fraise-Runner-v15-debug.apk](apk/runner/Fraise-Runner-v15-debug.apk) |
| v16 | 16 | [Fraise-Runner-v16-debug.apk](apk/runner/Fraise-Runner-v16-debug.apk) |
| v17 | 17 | [Fraise-Runner-v17-debug.apk](apk/runner/Fraise-Runner-v17-debug.apk) |
| v18 | 18 | [Fraise-Runner-v18-debug.apk](apk/runner/Fraise-Runner-v18-debug.apk) |
| v19 | 19 | [Fraise-Runner-v19-debug.apk](apk/runner/Fraise-Runner-v19-debug.apk) |
| v20 | 20 | [Fraise-Runner-v20-debug.apk](apk/runner/Fraise-Runner-v20-debug.apk) |
| v21 | 21 | [Fraise-Runner-v21-debug.apk](apk/runner/Fraise-Runner-v21-debug.apk) |
| v22 | 22 | [Fraise-Runner-v22-debug.apk](apk/runner/Fraise-Runner-v22-debug.apk) |
| v23 | 23 | [Fraise-Runner-v23-debug.apk](apk/runner/Fraise-Runner-v23-debug.apk) |
| v24 | 24 | [Fraise-Runner-v24-debug.apk](apk/runner/Fraise-Runner-v24-debug.apk) |
| **v25 — version courante** | **25** | **[Fraise-Runner-v25-debug.apk](apk/runner/Fraise-Runner-v25-debug.apk)** |

> **Installation propre obligatoire depuis la v16 ou une version antérieure :** l’ancien keystore debug a été perdu lors d’une réinitialisation de la sandbox. La v17 a introduit un nouveau signataire et **ne peut pas être installée par-dessus la v16**. Désinstalle d’abord l’ancienne version, puis installe directement l’APK v25 avec le lien ci-dessus ; n’utilise pas le bouton de mise à jour depuis la v16. Cette réinstallation efface le profil et les pièces stockés localement.

Compatible avec **Android 6.0 (API 23) ou supérieur** et **OpenGL ES 2.0**. Les nouveaux APK sont dans `apk/runner/`. Les anciens APK du jeu de la pelle sont conservés dans `apk/` et dans l’historique Git.

La version courante est enregistrée dans `version.properties`. À partir de la v17, les versions du runner sont signées avec la même clé pour tester les mises à jour, et chaque build versionné conserve les APK précédents. La transition exceptionnelle depuis la v16 est documentée ci-dessus ; chaque nouveau build compare désormais sa signature à celle de l’APK précédent. Les continuités **v18 → v19**, **v19 → v20**, **v20 → v21**, **v21 → v22**, **v22 → v23**, **v23 → v24** et **v24 → v25** ont été vérifiées. Une publication de production devra utiliser un keystore de release unique, jamais des clés de débogage différentes.

## Testeur de mise à jour

À chaque lancement, l’application consulte d’abord la release signée prioritaire :

`https://api.github.com/repos/VoldirFr/Fruly-game/releases/latest`

- Le tag doit être `v` suivi d’un entier positif : `v4`, `v10`, `v100`, etc. Une version plus récente ouvre une boîte de dialogue et l’installation reste manuelle.
- Si aucune release n’existe (**HTTP 404**) et que l’APK installé est un build **debug**, le testeur consulte alors `version.properties` sur la branche GitHub configurée, via l’API officielle `contents` avec le seul paramètre exact `ref=<branche>`.
- Le canal debug propose uniquement `apk/runner/Fraise-Runner-v<version>-debug.apk` sur cette même branche. La boîte de dialogue affiche clairement qu’il s’agit d’un **APK debug de test, pas d’une release signée pour la production**.
- Les builds **release** désactivent complètement ce repli avec `DEBUG_UPDATES_ENABLED=false` : ils acceptent uniquement les releases signées et affichent explicitement « Aucune release signée n’est publiée » si nécessaire.
- Les erreurs distinguent désormais l’absence de release, la branche introuvable, une URL refusée, une version invalide et un problème réseau au lieu d’afficher uniquement un message générique.

Le dépôt doit être public et les releases doivent contenir l’APK `Fraise-Runner-v<version>-release.apk`. Seules les URLs HTTPS exactes de `api.github.com` et `github.com/VoldirFr/Fruly-game` sont acceptées, sans identifiants ni fragment. Le canal release refuse toute query ; le canal debug refuse toute query autre que le `ref` exact de la branche. Le testeur ne suit aucune redirection. Le bouton de téléchargement debug ouvre une URL `github.com/raw/...` exacte ; seul le navigateur peut ensuite suivre la redirection propre à GitHub. Tout nouveau domaine devra faire l’objet d’une autorisation explicite. Aucune clé ou aucun token GitHub n’est intégré dans l’application. Les releases ne sont pas créées automatiquement par le build. Le gameplay fonctionne hors ligne.

`./scripts/build-versions.sh` enregistre la branche Git courante dans l’APK debug avec `-PfrulyUpdateBranch`. La variable locale `FRULY_UPDATE_BRANCH` permet de la remplacer. Après la fusion de la PR, les prochaines versions devront être compilées depuis `main` pour utiliser ce canal stable. Les anciennes versions **v7 et v8** ne contiennent pas ce correctif : il faut les remplacer manuellement par **v20**. À partir de **v9**, le canal debug est déjà actif et peut proposer les versions suivantes, sous réserve de la transition de signature documentée ci-dessus.

## Signature release et sécurité du téléchargement

- Les APK `debug` servent aux tests et ne garantissent aucun statut Play Protect. La confiance dépend de la signature release, du keystore et du canal de distribution.
- `./scripts/create-release-keystore.sh` crée localement un keystore RSA dans `$HOME/.fruly/`, sans écraser une clé existante. Les formats de keystore sont exclus de Git.
- `./scripts/build-secure-release.sh` exige `FRULY_KEYSTORE`, `FRULY_KEY_ALIAS`, `FRULY_STORE_PASSWORD` et `FRULY_KEY_PASSWORD`. Il refuse une configuration incomplète, vérifie l’APK avec `apksigner`, compare le signataire au release précédent et n’incrémente la version qu’après succès.
- Les mots de passe doivent rester dans l’environnement local. Ne les envoie pas dans le chat et ne commit jamais le keystore.
- Le HTTP en clair, les sauvegardes cloud et les transferts de données sont désactivés. Une release signée avec une nouvelle clé ne peut pas mettre à jour un APK debug : une réinstallation sera nécessaire et les données locales ne seront pas sauvegardées.
- Le workflow a été testé avec un keystore jetable sur deux versions isolées, puis la clé et les APK de test ont été supprimés. Aucune release de production n’est générée sans ton keystore.

## Compiler la version suivante

Prérequis : JDK 17, SDK Android 35, Build-Tools 35.0.0 et OpenGL ES 2.0 pour exécuter le jeu.

```bash
export ANDROID_HOME=/chemin/vers/le/sdk-android
./scripts/build-versions.sh
```

Cette commande lit `currentVersion` dans `version.properties`, teste la logique du runner et le versionnage, puis compile **la version suivante**. Avec `currentVersion=v25`, elle produit `v26` ; les transitions `v9 → v10` et `v99 → v100` fonctionnent également. Elle vérifie les métadonnées et compare la signature à l’APK précédent avant d’exporter le nouvel APK et d’incrémenter `version.properties`. En cas d’échec, le numéro courant ne change pas et aucun APK existant n’est écrasé.

Pour compiler sans incrémenter la version courante :

```bash
./gradlew exportDebugApk
```

Une version précise peut toujours être reproduite avec `-PfrulyVersion=v20`, par exemple. Pour un build debug manuel depuis une branche autre que `main`, ajoute aussi `-PfrulyUpdateBranch=<branche>` à la commande Gradle.

## Vérifications

```bash
./scripts/test-runner.sh
./scripts/test-meshes.sh
./scripts/test-versioning.sh
./scripts/test-player.sh
./scripts/test-security.sh
./gradlew clean assembleDebug lintDebug
```

Le projet utilise uniquement le SDK Android et OpenGL ES : aucune bibliothèque tierce n’est nécessaire. Seule la vérification de mise à jour utilise le réseau.

### v25

Chaque bras forme une surface continue de l’épaule à la main. Le coude guide la courbe et le rayon de courbure reste supérieur à celui du bras pour éviter les replis. Le rendu réutilise le même tampon pour les deux côtés. Les 1 199 contrôles passent, dont les tests de continuité des positions et des normales.

SHA-256 de l’APK `6309250f05503b5cba94f58fac9fe578de9600fe8d34d881cbf5b914eb341ec7`

### v24

La demi-fraise sans feuilles porte son visage sur la coupe et ses graines sur le dos bombé. Les six fruits alternent les appuis, ouvrent les bras au saut simple et les lèvent au saut maintenu. La roulade se fait autour du torse, membres repliés. Les commandes et les collisions restent inchangées.

Les 989 contrôles passent. Rendu des quatre mouvements vérifié hors écran et signature debug identique à la v23.

SHA-256 de l’APK `a6f653862f59eb8d5e6a57185cf18ec7b3bf16de794bc6eafd2c158d1fb5c800`

### v23

Six fruits sans accessoires, dont trois cubes de passion animés par des rebonds décalés. La banane et la mangue sont disponibles gratuitement dans le vestiaire. Les 866 contrôles passent. Rendus OpenGL hors écran et signature debug vérifiés.

SHA-256 de l’APK `3a94aac83bd9a440fea5cdc0042726298d6af96085bcde3dfe9783d77d1606b7`

### v22

Refonte des quatre personnages 3D. Le visage pointe vers la caméra au menu, puis vers la piste après un demi-tour de 0,55 seconde. Les cinq suites passent les 794 contrôles, dont la validation des quatre maillages et du sens de la course. Installation et départ vérifiés sur émulateur Android. La signature debug correspond à la v21.

SHA-256 de l’APK `0aa1938a7e081ba091821e07d08341ee46bad69fec417380f152f5b4c9765fdb`

### v21

La simulation avance par pas fixes de 10 ms pour conserver les mêmes collisions aux différentes fréquences d’affichage. Les cinq suites totalisent **777 contrôles**. Elles couvrent notamment un saut face à une poivrière et une rangée de sept pièces à huit fréquences entre 20 et 144 images/s.

APK debug vérifié sur émulateur Android 9, en 360 × 640 avec rendu logiciel. Compilation directe avec ECJ, AAPT2, D8, zipalign et apksigner du SDK 35. La signature correspond à la v20. La fluidité reste à mesurer sur téléphone. SHA-256 de l’APK : `f3986bfa2632e4b557c77b401c3e8e3fc6ec0d168723b45e00a541426e70f20d`.

### Historique v20

Pour la **v20**, les cinq suites totalisent **742 contrôles automatisés**, dont **313 nouveaux contrôles** du cycle de course, du rebond, de la compression, du clignement, de la continuité des phases et des géométries lissées. Les builds debug/release et `lintDebug` réussissent, avec `No issues found.` L’APK exporté porte `versionCode='20' versionName='v20'`, sa signature est valide et son signataire est identique à celui de la v19 ; les empreintes des **22 APK précédents** sont inchangées et **23 APK** sont conservés au total. APK v20 : **152 559 octets**, SHA-256 `1cb69628259c283130c2cacec7ec4f4088f41768c6c59d2c4d0c51cd3708931b`.

Les six shaders OpenGL ES 100 sont validés avec `glslangValidator 16.7.0`. Les modèles et les poses des quatre personnages ont également été contrôlés par **rasterisation logicielle avec z-buffer**. Aucune validation sur appareil Android n’est revendiquée : le rendu, les performances et les animations restent à essayer sur un appareil réel.

## Références visuelles

- [Guide visuel des fraises lyophilisées — Eherbal](https://eherbal.co/what-do-freeze-dried-strawberries-look-like-a-visual-guide-to-their-unique-appearance/)
- [Fraises lyophilisées — L’Île aux Épices](https://ileauxepices.com/fruits-secs/746-fraise-lyophilisee.html)
- [Conseils et guide des fraises lyophilisées — Lyochef](https://lyochef.com/blogs/guides-conseils-pratiques/fraise-lyophilisee)
- [Mix de fruits lyophilisés — Früly](https://fruly.fr/products/food-and-beverage-example-product-3)
- [Dés de fruit de la passion et autres fruits lyophilisés — VFD](https://vfdfoodsupply.com/en-us/collections/freeze-dried-fruits)
- [Fruit du dragon rouge lyophilisé — Arctic Farms](https://arcticfarms.com/products/freeze-dried-organic-dragon-fruit)
