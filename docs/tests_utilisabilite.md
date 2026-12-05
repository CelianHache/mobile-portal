# Tests d'utilisabilité - TeleDiorama 180

## 1. Objectif et hypothèses

On teste ce qu'une personne fait seule avec le diorama, **une fois l'installation faite** : la configuration de Tailscale (clé d'API, VPN) est réalisée une seule fois par la personne qui installe le boîtier et n'entre pas dans le test.

On cherche à vérifier ces hypothèses. Chacune peut être réfutée par les mesures.

| # | Hypothèse | Tâche | Seuil de validation |
| :--- | :--- | :--- | :--- |
| H1 | Une personne qui n'a jamais vu l'application ouvre un appel vers l'autre diorama sans aide. | T1 | Au moins 3 personnes sur 4 réussissent sans aide en moins de 2 min. |
| H2 | Les personnes parviennent à faire remplir la fenêtre du boîtier par l'image fisheye (zoom, étirement, pincer). | T2 | Au moins 3 sur 4 réussissent en moins de 3 min. |
| H3 | Les personnes trouvent comment couper et allumer leur micro sans raccrocher. | T3 | Au moins 3 sur 4 réussissent en moins de 1 min. |
| H4 | Les personnes savent terminer un appel, y compris depuis le mode portail plein écran (geste caché : appui long ou retour). | T4 | Au moins 3 sur 4 réussissent en moins de 1 min. |
| H5 | Une personne comprend et accepte une demande d'appel entrante. | T5 | Au moins 3 sur 4 acceptent en moins de 30 s, sans refuser par erreur. |

Points de vigilance qu'on observera en particulier :

- le **pincement à deux doigts** pour zoomer et le glisser pour déplacer l'image sont-ils découverts, ou les personnes passent-elles par les curseurs ?
- le **toucher** qui affiche les réglages et l'**appui long** qui quitte le mode portail sont-ils trouvés ?
- l'écran d'accueil (onglets « Réseau local » et « Tailscale », adresses IP) est-il compréhensible pour une personne non technique ?


## 2. Rôles

| Rôle | Mission |
| :--- | :--- |
| Modérateur·trice | Accueille, lit le script mot pour mot, donne les tâches, relance de façon neutre. Seule personne qui parle. |
| Observateur·trice | Chronomètre, compte les appuis et les erreurs, note les citations dans la grille. Tient le téléphone B (l'« autre lieu »). |


## 3. Déroulement d'une séance (≈ 20 min)

| Étape | Durée |
| :--- | :--- |
| Accueil, script, consentement | 2 min |
| Questions de profil | 2 min |
| 5 tâches, avec un SEQ après chacune | 12 min |
| SUS | 2 min |
| Entrevue finale, remerciements | 2 min |

### Script d'accueil (à lire mot pour mot)

> Bonjour et merci d'être là. Nous travaillons sur TeleDiorama, une application qui transforme un téléphone posé dans ce boîtier en fenêtre vers un autre lieu : vous voyez et entendez ce qui se passe là-bas, et on vous voit de l'autre côté.
>
> Aujourd'hui, nous testons l'application, pas vous. Il n'y a pas de mauvaise réponse. Si quelque chose est confus, c'est l'application qui a un problème, et c'est exactement ce que nous cherchons. Vous ne pouvez pas nous blesser : dites tout ce que vous pensez, même les critiques.
>
> Je vais vous lire de petites situations, une à la fois. Essayez de faire comme si vous étiez seul·e chez vous. Pendant ce temps, dites à voix haute ce que vous cherchez, ce que vous pensez et ce qui vous surprend. Je ne pourrai pas vous aider pendant les tâches, mais je répondrai à toutes vos questions à la fin.
>
> Vous pouvez arrêter à tout moment. Avez-vous des questions avant de commencer ?

### Relances neutres (après avoir compté jusqu'à 10 en silence)

- « Qu'est-ce que vous cherchez ? »
- « Que pensez-vous qu'il faut faire ? »
- « Si vous étiez seul·e, que feriez-vous ? »
- Si la personne oublie de parler : « Qu'est-ce que vous pensez en ce moment ? »

On ne corrige jamais, on n'indique jamais où appuyer, on ne justifie jamais l'application.

## 4. Tâches et critères de succès

**Contexte lu une seule fois avant T1 :**

> Vous êtes étudiant·e à Chicoutimi. Vos parents, qui habitent loin, ont un diorama comme celui-ci dans leur salon. Le téléphone devant vous est celui de votre diorama. L'appareil de vos parents s'appelle « *[nom Tailscale de B]* ».

**Ordre des tâches** : T1 est toujours la première (elle ouvre l'appel nécessaire à T2 et T3). T2 et T3 sont indépendantes : on alterne leur ordre (P1 et P3 : T2 puis T3 ; P2 et P4 : T3 puis T2) pour limiter l'effet d'apprentissage. T4 termine l'appel, puis T5 en reçoit un nouveau.

| Tâche | Consigne lue à la personne | Succès (sans aide) | Limite | Erreurs à noter |
| :--- | :--- | :--- | :--- | :--- |
| **T1 - Appeler** | « Vous avez envie de voir ce qui se passe chez vos parents. Faites en sorte de les voir à l'écran. » | Appel établi avec B et vidéo de B visible. (La personne observatrice accepte la demande sur B 3 s après l'avoir reçue.) | 2 min | Saisie d'une adresse au hasard, appui sur un appareil hors ligne, changement d'onglet inutile, ouverture de la console. |
| **T2 - Cadrer le portail** | « L'image de chez vos parents ne remplit pas la fenêtre du boîtier : on voit un rond entouré de noir. Réglez l'affichage pour que leur salon remplisse toute la fenêtre, comme une vraie fenêtre. » | Plus aucun coin noir visible à travers l'ouverture du boîtier, et l'image n'est pas déformée au point d'être méconnaissable (jugé par la personne observatrice). | 3 min | Bascule vers le journal, appui sur « Raccrocher », réglages remis à zéro par erreur, sortie involontaire du mode portail. **Noter aussi** : pincement découvert (oui/non), curseurs utilisés (oui/non). |
| **T3 - Couper puis rallumer le micro** | « Le téléphone sonne dans votre cuisine et vous devez répondre quelques instants. Vous ne voulez pas que vos parents entendent votre conversation, mais vous voulez continuer à les voir. » Une fois le micro coupé : « Vous avez raccroché votre téléphone. Faites en sorte que vos parents vous entendent de nouveau. » | Micro coupé puis réactivé, appel toujours en cours du début à la fin. | 1 min | Appel raccroché, volume du téléphone baissé à la place, sortie de l'application, micro laissé coupé. |
| **T4 - Terminer l'appel** | « Votre conversation est finie. Terminez-la. » (Si la personne n'est pas en mode portail, la personne modératrice l'y place avant la consigne, sans commentaire : « Je remets l'écran comme dans le boîtier. ») | Retour à l'écran d'accueil, appel terminé. | 1 min | Toucher simple répété, sortie de l'application au lieu de raccrocher, appui sur un bouton sans rapport. **Noter** : appui long découvert (oui/non), bouton retour utilisé (oui/non). |
| **T5 - Recevoir un appel** | La personne observatrice lance un appel depuis B. Consigne : « Vos parents essaient de vous joindre. Faites en sorte de les voir. » | Demande acceptée, vidéo de B visible. | 30 s | Appui sur « Refuser », demande ignorée. |

Juste après **chaque** tâche, réussie ou non, la personne répond au SEQ (section 5).

### Niveaux de réussite (à noter dans la grille)

| Code | Résultat | Définition |
| :--- | :--- | :--- |
| S | Succès | Tâche accomplie correctement, sans aide. |
| SD | Succès avec difficulté | Accomplie, mais avec des détours ou plusieurs tentatives. |
| SA | Succès avec aide | Accomplie seulement après une intervention (à éviter). |
| E | Échec | Mauvais résultat (ex. : appel raccroché au lieu de couper le micro). |
| A | Abandon | La personne renonce ou dépasse la limite de temps. |

Seuls S et SD comptent comme réussites pour valider une hypothèse.

## 5. Mesures et questionnaires

| Composante | Mesure | Outil |
| :--- | :--- | :--- |
| Efficacité | Niveau de réussite par tâche ; nombre et nature des erreurs | Grille d'observation |
| Efficience | Temps (début de la consigne → succès) ; nombre d'appuis | Chronomètre ; enregistrement d'écran avec les appuis affichés |
| Satisfaction | SEQ après chaque tâche ; SUS en fin de séance ; citations | Formulaire en ligne ; grille |
| Apprenabilité | Gestes découverts seuls (pincer, toucher, appui long) | Grille (colonnes oui/non) |

### Questions de profil (avant les tâches)

1. Dans quelle tranche d'âge êtes-vous ? (18-24, 25-34, 35-49, 50 et plus)
2. À quelle fréquence faites-vous des appels vidéo ? (jamais, quelques fois par an, chaque mois, chaque semaine, chaque jour)
3. Avec quelles applications ? (réponse libre)
4. Avez-vous déjà utilisé un VPN ou Tailscale ? (oui / non / je ne sais pas ce que c'est)
5. Avez-vous des proches qui vivent loin de vous et que vous aimeriez voir plus souvent ? (oui / non)

### SEQ - après chaque tâche

> Dans l'ensemble, cette tâche était… 1 (très difficile) à 7 (très facile)

Un SEQ nettement sous 5,5 signale une tâche problématique, même si elle est réussie.

### SUS - en fin de séance

Chaque énoncé est noté de 1 (pas du tout d'accord) à 5 (tout à fait d'accord), dans cet ordre :

1. Je voudrais utiliser ce système fréquemment.
2. Ce système est inutilement complexe.
3. Ce système est facile à utiliser.
4. J'aurais besoin du soutien d'une personne technicienne pour être capable d'utiliser ce système.
5. Les différentes fonctionnalités de ce système sont bien intégrées.
6. Il y a trop d'incohérences dans ce système.
7. La plupart des gens apprendront à utiliser ce système très rapidement.
8. Ce système est très lourd à utiliser.
9. Je me suis senti·e très en confiance en utilisant ce système.
10. J'ai eu besoin d'apprendre beaucoup de choses avant de pouvoir utiliser ce système.

Lecture : environ 68 = dans la moyenne ; au-dessus de 80 = très bon ; sous 51 = l'utilisabilité devient une priorité. Avec 4 personnes, le score reste indicatif.

### Entrevue finale (questions ouvertes, neutres)

1. « Qu'est-ce qui vous a le plus dérouté·e ? »
2. « Qu'est-ce qui vous a le plus plu ? »
3. « Comment décririez-vous cette application à un proche ? »
4. « Si vous pouviez changer une seule chose, ce serait quoi ? »
5. « Est-ce que vous installeriez un diorama chez vous ou chez vos proches ? Pourquoi ? »

### Formulaire de consentement

> **TeleDiorama 180 - Test d'utilisabilité (cours d'Informatique mobile, UQAC)**
>
> Je comprends que :
>
> - ce test évalue l'application et non mes compétences ;
> - l'écran du téléphone est enregistré pendant la séance, mais ni mon visage ni ma voix ;
> - mes réponses sont anonymisées (je suis identifié·e par un numéro, P1 à P4) et servent uniquement au rapport du cours ;
> - je peux arrêter le test à tout moment, sans avoir à me justifier.
>
> J'accepte de participer : ☐ oui
>
> Numéro de participation : P___   Date : __________   Signature : ____________________

## 6. Après les tests : analyse pour la dernière séance

1. **Chiffres** : réussite par tâche en « x sur 4 » (pas de pourcentages) ; temps médian des seules tâches réussies ; SEQ médian par tâche ; SUS moyen comparé aux seuils 51 / 68 / 80.
2. **Problèmes** : regrouper les erreurs et citations semblables, puis classer chaque problème :
   - **Critique** : empêche une grande partie des personnes de réussir la tâche ;
   - **Sérieux** : frustre plusieurs personnes, risque d'abandon ;
   - **Mineur** : agace, mais la tâche reste faisable.
   Pour décider : impact, fréquence (combien de personnes), persistance.
3. **Constats** au format constat → preuve → recommandation actionnable. Exemple de forme (à remplir avec les vraies données) :
   > **Constat (sévérité).** *x* personnes sur 4 n'ont pas trouvé comment quitter le mode portail (T4).
   > **Preuves.** SEQ médian de *y*/7 ; *z* personnes ont touché l'écran plusieurs fois ; citation : « … ».
   > **Recommandation.** *Une modification précise et vérifiable de l'interface.*
4. **Graphiques** : barres empilées (S/SD/SA/E/A par tâche), temps par tâche en points, SEQ par tâche, SUS par rapport aux seuils, tableau des problèmes par sévérité.
5. **Points positifs** à conserver, et les limites du test (petit échantillon, camarades plus technophiles que la cible).
