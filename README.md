# La course aux Früly

Jeu mobile Android de course infinie en **vraie 3D OpenGL ES 2.0**, inspiré des endless runners. Un fruit lyophilisé aux formes organiques arrondies court sur une table en bois infinie à **3 voies** et collecte des **pièces dorées**. Plusieurs personnages expressifs à débloquer et à sélectionner sont disponibles.

## Accueil et profil

- Au premier lancement, ou si aucun pseudo n’est enregistré, l’application demande un **pseudo de 1 à 20 caractères** avant d’afficher l’accueil.
- L’accueil donne accès à **Jouer**, **Boutique**, **Laboratoire** et aux paramètres. Le bouton **Tutoriel** des paramètres affiche les commandes dans une fenêtre superposée.
- Un bouton **cintre** placé à côté de **Jouer** ouvre **Mes skins**. Le nom du personnage sélectionné est affiché sur l’accueil.
- Le personnage sélectionné est visible dans la scène 3D derrière les boutons, à travers une surcouche translucide. **Jouer** retire le menu et lance immédiatement l’animation du verre, sans toucher supplémentaire et sans recréer le renderer.
- Le pseudo, le compteur de pièces et le record sont affichés sur l’accueil et partagés avec le jeu grâce à `PlayerProfile`.
- Les paramètres permettent de modifier le pseudo, de couper ou réactiver le son et d’**entrer un code de 8 caractères maximum**.
- La **Boutique** et le **Laboratoire** affichent quatre cases par ligne, avec défilement vertical. Le solde et la flèche vers le menu restent visibles. Chaque case affiche un aperçu 3D, un nom court et le prix ou la mention « Possédé ».
- Toucher une case ouvre sa fiche par-dessus la grille. Le bouton **Retour**, un toucher extérieur ou le retour Android ferment la fiche sans quitter la grille. Un achat réussi met à jour le solde et ferme la fiche. Si le défi est incomplet ou le solde insuffisant, la fiche explique ce qui manque.
- Les changements de menu utilisent un fondu de 210 ms. L’accueil dégage le centre pour laisser voir le personnage.
- Le retour Android ramène du jeu ou des écrans secondaires vers l’accueil.

## Boutique et skins

- La **Fraise lyophilisée** est le skin gratuit par défaut. Les profils créés avant les skins la conservent automatiquement, sans migration ni perte des pièces.
- Sept fruits et deux yaourts sont proposés de **1 000 à 2 600 pièces** (+200 par palier achetable) selon le record de pas en une partie. Les seuils des fruits restants sont inchangés.
- Le trio de passion se débloque uniquement par code dans les paramètres. Les joueurs qui le possèdent déjà le conservent.
- **Mes skins** affiche le fruit équipé dans une fenêtre centrée sur l’accueil. Les flèches parcourent uniquement les personnages possédés. La croix équipe le fruit affiché et enregistre le choix pour les prochaines courses. Le retour Android permet de quitter sans le modifier.
- Les achats déduisent le prix du solde persistant et empêchent tout double achat.

## Rendu 3D et animation

- Les neuf fruits ont des volumes sculptés, des pores mats et un éclairage cartoon. Ils courent sans accessoires.
- Les onze personnages ont des **yeux avec clignement**, un regard qui suit les changements de voie, des sourcils et des joues. Les trois cubes de passion ont chacun leur visage et rebondissent en cascade à chaque appui.
- La course anime des **bras courbes et des jambes à deux segments**, avec genoux, coudes, mains et pieds articulés. Les balanciers sont opposés, les appuis se succèdent et le corps rebondit avec une légère compression et un étirement.
- Les sauts étirent le personnage selon sa vitesse verticale et replient ses membres. Les changements de voie inclinent le corps, tandis qu’une **ombre portée douce** reste au sol et s’atténue avec la hauteur.
- Les pièces sont biseautées et animées en rotation avec une inclinaison variable. Le gobelet de Matcha flotte et pivote doucement, les mousses sont arrondies et les couleurs de l’eau et des tsunamis sont interpolées par sommet.
- Les meubles, poignées, salières, poivrières et fourchettes utilisent des arêtes adoucies. Ces améliorations sont **uniquement visuelles** : hitbox, collisions, prix, scores et mécaniques de jeu sont inchangés.

## Jouer

- **Glisser à gauche ou à droite** pour changer de voie dès le glissement, sans lever le doigt.
- **Glisser vers le haut** déclenche le saut dès le mouvement, sans attendre de lever le doigt.
- **Maintenir le glissement vers le haut** réduit la gravité pendant la charge et permet un saut environ deux fois plus haut.
- **Toucher l’écran** reste une alternative pour effectuer un saut simple.
- **Glisser vers le bas en l’air** provoque une descente très rapide au sol. **Glisser vers le bas au sol** déclenche une roulade basse pour passer sous les fourchettes.
- Le compteur avance de **5 pas par seconde** de course active, quelle que soit la vitesse. Seul le Label Vegan multiplie les pas.
- Les pièces dorées alimentent le compte du joueur. Les parcours génèrent environ moitié moins de pièces que dans la v26. Une pièce verte conserve sa valeur de trois pièces.
- Les pièces au sol forment des trains de trois sur une voie ou des lignes de trois sur toute la largeur.
- Les arcs de six pièces suivent un saut simple et ceux de huit un saut maintenu. La première et la dernière pièce sont au sol. Leur espacement et celui des obstacles dépendent de la vitesse prévue au passage du joueur.
- La vitesse du joueur augmente de **0,05 toutes les 10 secondes**, en plus de la progression liée à la distance, avec un plafond de 60 unités par seconde. La piste atteint en moyenne deux rangées par seconde à pleine vitesse.
- Utiliser les boutons en haut pour **mettre en pause** ou **couper le son**.
- **Rejouer** masque immédiatement le panneau de fin et relance l’introduction.

La table, les veines du bois, les fruits, leurs graines, leurs détails et les pièces sont générés procéduralement. Aucun modèle 3D, texture ou moteur tiers n’est nécessaire.

## Obstacles et vagues

- Les croûtons grillés se franchissent avec un saut simple. Les miettes sont décoratives. Le verre reste présent dans l’introduction.
- La distance entre les rangées dépend de la vitesse avec une progression plus lente à grande vitesse. Après une zone protégée, le jeu réessaie de placer une rangée dès que le passage est libre.
- La salière debout demande un saut haut. Couchée le long de la piste, elle demande un saut maintenu. La poivrière debout impose un changement de voie. En travers de la piste, elle se franchit avec un saut simple.
- Deux **fourchettes croisées** peuvent occuper trois voies avec leurs dents vers le haut. Chaque fourchette est modélisée individuellement avec manche, col, tête et quatre dents, puis deux instances sont croisées à **±42°** avec un pivot commun et des profondeurs séparées. Il faut être sur leur **voie centrale et faire une roulade** pour passer dessous ; le saut ne permet de les franchir sur aucune voie. Une zone sans obstacle laisse au joueur le temps de finir sa roulade et de se replacer.
- Un saut simple suffit pour franchir la **vague basse sur les trois voies**.
- Le **tsunami géant sur deux voies** dépasse la hauteur du saut chargé. Il faut rejoindre la seule voie libre, à gauche ou à droite.
- Les vagues classiques conservent les obstacles, les pièces et les objets de laboratoire. Le jeu décale leur point de départ selon leur vitesse pour séparer les arrivées.
- `RunnerGame.MotionSpeed` paramètre **trois vitesses non nulles** : lent `×1,15`, normal `×1,30` et rapide `×1,50`. Chaque tsunami en tire une aléatoirement au spawn ; l’avertissement s’adapte à cette vitesse.
- L’interface indique **SAUTE !**, **VOIE GAUCHE** ou **VOIE DROITE** à l’approche du tsunami.

## Obstacles de cuisine

- Le grille-pain envoie six tranches très grillées sur la même cible. La pile grandit à chaque arrivée. Un saut simple ou un changement de voie suffit.
- Le robinet ferme la voie indiquée avec un jet. Il faut changer de voie, même avec un saut haut.
- Le rouleau tourne sur les trois voies. Sous Surgélation, un choc le renvoie en roulant. Un saut simple permet de le franchir. Le générateur réserve la réception.
- Trois couteaux pendent au-dessus de la piste. Un ou deux vibrent puis tombent pointe en bas sur les voies marquées. Laisse-toi guider par le marquage et choisis une voie libre.
- Le batteur couvre les trois voies. Fais une roulade sous un fouet en rotation. Évite le fouet en panne au sol, signalé par une fumée noire.
- La pile d’assiettes est trop haute pour un saut chargé. Change de voie.
- Les annonces dépendent du temps restant jusqu’à la collision. Les appareils latéraux sont décoratifs. Le Matcha protège contre les six dangers et le label Sans sucre ajouté les retire pendant son effet.

## Cuisine, poursuite et intro

- La cuisine sous verrière donne sur un verger et un moulin animé. Les suspensions suivent les arceaux, les façades des meubles sont encadrées et la crédence rejoint les plans de travail.
- Les quatre variantes de planches partagent le même pas de 4 unités. Un fond continu ferme les joints sous les lattes et les bordures. La géométrie fixe est regroupée en maillages à l’initialisation du rendu.
- Les plans de travail latéraux accueillent un évier à deux bacs, une plaque à quatre foyers avec sa hotte, une planche de légumes et six seaux Früly empilés sur trois niveaux. Les meubles hauts laissent des ouvertures pour la hotte, le robinet et la pyramide.
- La caméra contourne le fruit en restant dans l’allée centrale. Les tests contrôlent le dégagement par rapport aux meubles et aux luminaires toutes les 10 ms pendant l’introduction.
- L’introduction, la course et la défaite partagent la même vue pour la cuisine et la piste. La caméra suit légèrement les changements de voie et conserve le cadrage de course (y = 4,2 et z = 9,4).
- Une orange heurte le verre, qui pivote vers la piste autour du bord de sa base. Son inclinaison finale correspond au contact des deux bords avec la table. Le niveau reste horizontal. Le jet continu suit les volumes quittant le bord du verre et la nappe grandit au rythme des impacts.
- Pendant la partie, l’eau reste derrière la fraise, suit ses changements de voie et anime des vagues dans le bas de l’écran. À la fin, elle submerge la table.
- Aucun filtre ni tutoriel automatique n’est affiché pendant le lancement ou la partie. Les contrôles sont uniquement disponibles via le bouton **Tutoriel** des paramètres.

La demi-fraise présente une coupe rouge au cœur pâle, mais avec une surface mate et irrégulière, des pores, des zones pâles, des akènes jaune pâle et des miettes rouges/roses. Cet aspect sec, poreux et friable suit l’apparence réelle des fraises lyophilisées plutôt que l’aspect brillant d’une fraise fraîche.

## Laboratoire

Les six bonus évoluent séparément. Le prérequis est le record de pas en une seule course. Les niveaux déjà achetés restent acquis.

| Niveau | Record requis | Prix en pièces | Durée | Label Vegan |
|---|---:|---:|---:|---:|
| 1 | Aucun | 300 | 7 s | ×2 |
| 2 | 1 000 | 300 | 10 s | ×2,5 |
| 3 | 2 000 | 750 | 15 s | ×3 |
| 4 | 4 000 | 1 000 | 20 s | ×3,5 |


## Surgélation et Sublimation du fruit

- La **Surgélation** teinte le fruit en bleu givré. Chaque choc projette l’obstacle sur le suivant, même sur une autre voie. Les deux éclatent en cristaux à l’impact. Si le Matcha est actif, il absorbe le premier choc. La Surgélation continue jusqu’à la fin de son compte à rebours.
- La **Sublimation** permet de suivre des chemins de pièces dans les airs en changeant de voie. Le parcours change de voie toutes les six pièces. Tu ramasses les pièces de ta voie. Avec le seau actif, tu attires les pièces des trois voies en vol. En fin de vol, une voie tirée au sort propose un autre bonus déjà acheté. Si tu ne possèdes que la Sublimation, le vol se termine sans bonus. La piste est dégagée à l’atterrissage.

## Label Sans sucre ajouté

Le médaillon bleu au sucre barré garde les croûtons et les poivrières couchées en travers, avec le temps de retomber entre deux sauts. Il retire les autres dangers déjà présents et préserve les vagues de Matcha. Le compteur affiche le temps restant.

## Label Vegan

Le médaillon vert multiplie les pas par 2, 2,5, 3 ou 3,5 selon son niveau. Le jeu conserve les fractions de pas pendant toute la course. Ramasser un nouveau label renouvelle sa durée.

## Seau de fruit

Chaque seau ramassé attire les pièces des trois voies pendant la durée débloquée. Les pièces prennent temporairement la forme de fruits. Les bonus du seau et du Matcha fonctionnent ensemble.

## Gobelet de Matcha

- Dans le **Laboratoire**, le **Gobelet de Matcha** protège le joueur en course.
- Après l’achat, l’objet est sauvegardé dans le profil, la fiche indique le prochain palier ou **MAX**, et le gobelet peut parfois apparaître dans une voie libre.
- Le gobelet crème porte un médaillon vert à deux feuilles, un couvercle vert sapin et un liseré pistache.
- Le ramassage active une jauge de **7 à 20 secondes** et une traînée de **bulles vertes** qui éclatent. Le HUD affiche le temps restant.
- Le prochain **obstacle fixe** touché disparaît et consomme l’effet. Une roulade réussie au centre des fourchettes préserve le bouclier. Une petite bouffée de fumée verte accompagne chaque destruction ou conversion par le Matcha.
- Au contact d’une vague, le bouclier est consommé. La vague verte repart pendant trois secondes, convertit les obstacles en groupes de pièces vertes qui suivent leur forme et épargne tous les bonus. Elle rétrécit en ralentissant avant de disparaître.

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
| v25 | 25 | [Fraise-Runner-v25-debug.apk](apk/runner/Fraise-Runner-v25-debug.apk) |
| v26 | 26 | [Fraise-Runner-v26-debug.apk](apk/runner/Fraise-Runner-v26-debug.apk) |
| v27 | 27 | [Fraise-Runner-v27-debug.apk](apk/runner/Fraise-Runner-v27-debug.apk) |
| v28 | 28 | [Fraise-Runner-v28-debug.apk](apk/runner/Fraise-Runner-v28-debug.apk) |
| v29 | 29 | [Fraise-Runner-v29-debug.apk](apk/runner/Fraise-Runner-v29-debug.apk) |
| v30 | 30 | [Fraise-Runner-v30-debug.apk](apk/runner/Fraise-Runner-v30-debug.apk) |
| **v31 — version courante** | **31** | **[Fraise-Runner-v31-debug.apk](apk/runner/Fraise-Runner-v31-debug.apk)** |

> **Installation propre obligatoire depuis la v16 ou une version antérieure :** l’ancien keystore debug a été perdu lors d’une réinitialisation de la sandbox. La v17 a introduit un nouveau signataire et **ne peut pas être installée par-dessus la v16**. Désinstalle d’abord l’ancienne version, puis installe directement l’APK v31 avec le lien ci-dessus ; n’utilise pas le bouton de mise à jour depuis la v16. Cette réinstallation efface le profil et les pièces stockés localement.

Compatible avec **Android 6.0 (API 23) ou supérieur** et **OpenGL ES 2.0**. Les nouveaux APK sont dans `apk/runner/`. Les anciens APK du jeu de la pelle sont conservés dans `apk/` et dans l’historique Git.

La version courante est enregistrée dans `version.properties`. À partir de la v17, les versions du runner sont signées avec la même clé pour tester les mises à jour, et chaque build versionné conserve les APK précédents. La transition exceptionnelle depuis la v16 est documentée ci-dessus ; chaque nouveau build compare désormais sa signature à celle de l’APK précédent. Les continuités **v18 → v19**, **v19 → v20**, **v20 → v21**, **v21 → v22**, **v22 → v23**, **v23 → v24**, **v24 → v25**, **v25 → v26**, **v26 → v27**, **v27 → v28**, **v28 → v29**, **v29 → v30** et **v30 → v31** ont été vérifiées. Une publication de production devra utiliser un keystore de release unique, jamais des clés de débogage différentes.

## Testeur de mise à jour

À chaque lancement, l’application consulte d’abord la release signée prioritaire :

`https://api.github.com/repos/VoldirFr/Fruly-game/releases/latest`

- Le tag doit être `v` suivi d’un entier positif : `v4`, `v10`, `v100`, etc. Une version plus récente ouvre une boîte de dialogue et l’installation reste manuelle.
- Si aucune release n’existe (**HTTP 404**) et que l’APK installé est un build **debug**, le testeur consulte alors `version.properties` sur la branche GitHub configurée, via l’API officielle `contents` avec le seul paramètre exact `ref=<branche>`.
- Le canal debug propose uniquement `apk/runner/Fraise-Runner-v<version>-debug.apk` sur cette même branche. La boîte de dialogue indique le canal bêta.
- Les builds **release** désactivent complètement ce repli avec `DEBUG_UPDATES_ENABLED=false` : ils acceptent uniquement les releases signées et affichent explicitement « Aucune release signée n’est publiée » si nécessaire.
- Les erreurs distinguent désormais l’absence de release, la branche introuvable, une URL refusée, une version invalide et un problème réseau au lieu d’afficher uniquement un message générique.

Le dépôt doit être public et les releases doivent contenir l’APK `Fraise-Runner-v<version>-release.apk`. Seules les URLs HTTPS exactes de `api.github.com` et `github.com/VoldirFr/Fruly-game` sont acceptées, sans identifiants ni fragment. Le canal release refuse toute query ; le canal debug refuse toute query autre que le `ref` exact de la branche. Le testeur ne suit aucune redirection. Depuis la v28, la bêta locale utilise l’API Contents de GitHub pour télécharger l’APK en privé après accord du joueur. Le navigateur reste disponible en secours. Tout nouveau domaine devra faire l’objet d’une autorisation explicite. Aucune clé ou aucun token GitHub n’est intégré dans l’application. Les releases ne sont pas créées automatiquement par le build. Le gameplay fonctionne hors ligne.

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

Cette commande lit `currentVersion` dans `version.properties`, teste la logique du runner et le versionnage, puis compile **la version suivante**. Avec `currentVersion=v31`, elle produit `v32` ; les transitions `v9 → v10` et `v99 → v100` fonctionnent également. Elle vérifie les métadonnées et compare la signature à l’APK précédent avant d’exporter le nouvel APK et d’incrémenter `version.properties`. En cas d’échec, le numéro courant ne change pas et aucun APK existant n’est écrasé.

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

La course fonctionne hors ligne. Les téléchargements et le module facultatif Google Play Jeux nécessitent une connexion.

### Sauvegarde Google Play Jeux

Sans configuration, le jeu conserve les données sur le téléphone. Le bouton des paramètres précise cette limite. Une désinstallation efface la progression locale.

1. Configurer les services de jeux dans la [Play Console](https://play.google.com/console/), activer les [parties enregistrées](https://developer.android.com/games/pgs/android/saved-games) et autoriser les comptes de test.
2. Associer un client Android au package `fruly.game` et à l’empreinte SHA-1 du certificat de distribution. Pour le canal de test v27, elle vaut `D7:A2:BD:F9:84:15:E3:1C:6B:63:0B:5E:2E:87:19:F6:B8:D9:96:43`. Le certificat de production demande une association distincte.
3. Définir `frulyPlayGamesId` avec le numéro de projet des services de jeux dans le fichier utilisateur `~/.gradle/gradle.properties`. Utiliser le build Gradle, qui inclut alors le SDK et le manifeste optionnels.
4. Sur deux appareils de test avec le même compte, envoyer puis restaurer la progression depuis **Paramètres → Sauvegarde Google Play Jeux**. Vérifier la confirmation avant remplacement, l’annulation et le cas hors ligne.

Le transfert est manuel. Le pseudo, les pièces, le record, les fruits possédés, le fruit sélectionné et les six objets du laboratoire voyagent ensemble. Le son reste local. En cas de conflit distant, le SDK choisit la dernière modification. Le jeu ne cumule jamais les deux soldes.

### v37

- La probabilité de deux obstacles par rangée classique augmente de 20 points tous les 200 pas et atteint 100 % à 1 000 pas. Les rangées spéciales gardent leurs propres règles.
- Le rouleau se déplace sur la piste et rebondit au contact des autres obstacles.
- Le prix des personnages augmente de 200 pièces par palier achetable.
- Les gestes répondent dès le glissement. En vol, le seau attire les pièces des trois voies. Sans seau, seule la voie du joueur compte.
- Le Label Vegan multiplie les pas par 2, 2,5, 3 ou 3,5 selon le niveau.
- SHA-256 de l’APK `192b94cffcbcfb8e07932024957c767bdc77099c9c9bc723922b8d1822955a8f`.

### v36

- Le bouton « Acheter des fruits » sur l’accueil ouvre le profil TikTok @fruly.fruit via Android.
- SHA-256 de l’APK `4e056ea41f82f0a077adc76efec2d64b11b2a2ea96cb434806d2969b5ad7b0df`.

### v35

- Correction de la fréquence des six bonus sur la piste. Les délais de la v33 sont doublés, soit quatre fois ceux de la v34. Les durées et les niveaux restent inchangés.
- SHA-256 de l’APK `89a3b8be5136af9801512d7c11bd8334625be30ed08d6fec6c470abfcd01d702`.

### v34

- Les six bonus ont quatre niveaux. Les améliorations dépendent du record personnel.
- Le Label Vegan atteint ×5. Les délais de génération des bonus sont divisés par deux, avec maintien des espaces de sécurité.
- SHA-256 de l’APK `b73bfa9346fa45110dc35f56f28513fe1de6dcb460612f6ce9f519d5389cd755`.

### v33

- Couteaux vibrants, batteurs en panne, piles de toasts et rouleau renvoyé au sol. Le délai cible entre deux tsunamis passe de 7–12 à 5–8,5 secondes, sous réserve d’une arrivée dégagée.
- Parcours aérien sur une seule voie à la fois et récompense limitée aux bonus possédés.
- Yaourts fraise et myrtille disponibles à 6 250 et 7 000 pas respectivement.
- Dans les paramètres, FRULYBOX offre 1 000 pièces une fois par profil local.
- SHA-256 de l’APK `e82e6a4c93fb052f5af3ae0845e3a74201a40b3e79b30c02807252848c166443`.

### v32

- Porte-couteaux, batteur et pile d’assiettes, avec avertissements adaptés à la vitesse.
- Surgélation et Sublimation au laboratoire. Les sauvegardes antérieures conservent leurs achats.
- Nouvelle cuisine sous verrière et animation du verre au départ.
- SHA-256 de l’APK `4d3ed617d541add5ffa319161546b9067006d2855dbf92ee380abc9bb445e0db`.

### v31

- Après une défaite, la surface de l’eau suit les planches de la piste entre les deux bordures. Les ondulations se poursuivent d’une planche à l’autre.
- Le cintre ouvre une fenêtre au-dessus de l’accueil. Les flèches permettent de parcourir les fruits obtenus. La croix valide la sélection.
- SHA-256 de l’APK : `02907d564ea4b78db409ce237e790c4991e214ce4f50b3d1560b41f3b4864b47`.

### v30

- Nouveaux labels Vegan et Sans sucre ajouté. Les achats de la v29 sont conservés.
- Cadence fixe de 5 pas par seconde hors bonus, environ deux rangées par seconde à pleine vitesse, flottaison du fruit avant le bilan.
- Les vagues de Matcha préservent les bonus et transforment les obstacles en formations de pièces vertes.
- L’installateur attend la confirmation Android et affiche les interruptions pour les futures mises à jour.
- SHA-256 de l’APK : `872f715595be3bb71257769ebc3e62492aa187555ae17e15cb3da9f10156b894`.

### v29

- Les anciens achats du laboratoire sont remis à zéro une seule fois sans remboursement. Pièces, fruits, pseudo et record sont conservés.
- Chaque bonus dispose de deux améliorations de durée. La protection du Matcha se consomme toujours au premier choc.
- Les salières debout et leurs zones de collision sont 10 % moins hautes. L’eau qui poursuit le joueur masque les obstacles et leurs ombres à mesure qu’elle les recouvre.
- SHA-256 de l’APK : `df1c89fee45e89602c546b18fa9aed553675979fba4ee55b2bb89cd5c513476c`.

### v28

- Installer cette première mise à jour par-dessus la v27 sans désinstaller le jeu. Pour les suivantes, toucher « Mettre à jour » au lancement. Android peut demander une autorisation pour cette source et une confirmation. Les contrôles système restent actifs.
- Le canal bêta local vérifie le package, le numéro, le nom de version et la signature avant de transmettre le fichier à Android. Les permissions d’installation sont réservées au manifeste debug local.
- Corrections de collisions au niveau des pieds, croûtons, densité des obstacles et Passion accessible par code uniquement. Sauvegarde locale pour cette bêta.
- SHA-256 de l’APK : `71c9d6c981d8081932aa147bb89cb3515ba3336c90560cff85951608a4602c34`.

### v27

La course aux Früly introduit le seau blanc à anse et étiquette, quatre formations de pièces, les nouveaux obstacles, les zones de récupération après les fourchettes et les changements du Matcha. Le tutoriel se trouve dans les paramètres.

SHA-256 de l’APK `3114ead692163c2c516250acad5e863439e8e9fc0eb477fe6e7d36bc0289df18`

### v26

La course passe à trois voies. Le tsunami bas se saute et le mur géant laisse une seule voie libre. Cette version introduit le grand verre animé, les nouveaux fruits, le carrousel 3D, les fourchettes croisées et le nouveau Matcha.

SHA-256 de l’APK `04fffb4aa6e9c914e665a788eb47a34b5a549c91315ce08974a3ea313201f043`

### v25

Chaque bras forme une surface continue de l’épaule à la main. Le coude guide la courbe et le rayon de courbure reste supérieur à celui du bras pour éviter les replis. Le rendu réutilise le même tampon pour les deux côtés. Les 1 199 contrôles passent, dont les tests de continuité des positions et des normales.

SHA-256 de l’APK `6309250f05503b5cba94f58fac9fe578de9600fe8d34d881cbf5b914eb341ec7`

### v24

La demi-fraise sans feuilles porte son visage sur la coupe et ses graines sur le dos bombé. Les neuf fruits alternent les appuis, ouvrent les bras au saut simple et les lèvent au saut maintenu. La roulade se fait autour du torse, membres repliés. Les commandes et les collisions restent inchangées.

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
