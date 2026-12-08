# Guide d'utilisation

TeleDiorama 180 relie deux téléphones pour former une fenêtre entre deux lieux : chacun montre en direct la pièce de l'autre.

## Avant de commencer

Il vous faut :

- deux téléphones Android 7.0 ou plus récents, avec l'application installée sur les deux ;
- soit un Wi-Fi commun, soit l'application [Tailscale](https://tailscale.com/download) sur les deux téléphones pour relier deux lieux éloignés ;
- pour le diorama : une lentille fisheye 180° clipsée sur la caméra frontale, un boîtier qui tient le téléphone et un chargeur.

Au premier lancement, autorisez la **caméra**, le **micro** et, sur Android 17 et plus, l'accès au **réseau local**. Sans ces autorisations, l'autre appareil ne vous voit pas, ne vous entend pas, ou ne peut pas vous joindre sur le même Wi-Fi.

## Appeler sur le même réseau

1. Ouvrez l'application sur les deux téléphones, onglet **Réseau local**.
2. Sur le téléphone **B**, notez l'adresse affichée sous **Cet appareil** (par exemple `192.168.1.42`).
3. Sur le téléphone **A**, saisissez cette adresse et appuyez sur **Se connecter**.
4. Une fenêtre d'attente s'affiche sur A ; **Annuler** abandonne la demande.
5. Sur B, appuyez sur **Accepter**.

Si rien ne se passe, le Wi-Fi empêche peut-être les appareils de se voir (fréquent sur les réseaux publics ou universitaires) : créez un point d'accès sur un des téléphones, ou utilisez Tailscale.

## Appeler à distance avec Tailscale

1. Installez Tailscale sur les deux téléphones, connectez-les au même compte et activez-le.
2. Dans l'application, onglet **Tailscale**, saisissez l'adresse Tailscale de l'autre téléphone (`100.x.y.z`) dans **Ou saisir une adresse**, puis appuyez sur **Se connecter**.

Pour voir directement la liste de vos appareils, collez une clé d'API Tailscale dans l'onglet **Tailscale** (une seule fois). Elle se crée dans la [console Tailscale](https://login.tailscale.com/admin/settings/keys), avec **Generate access token**. La liste montre alors :

- **●** *app ouverte* : appuyez dessus pour appeler ;
- **○** *app fermée* ou *hors ligne* : l'application n'est pas à l'écran sur cet appareil.

## Recevoir un appel

Une fenêtre **Demande de connexion** s'affiche : **Accepter** ou **Refuser**. Sans réponse, la demande est refusée au bout de 30 secondes.

L'application ne reçoit les appels que lorsqu'elle est **ouverte et à l'écran**.

## Pendant l'appel

- **Activer le micro** : le micro est **coupé au début de chaque appel**. Appuyez ici pour que l'autre lieu vous entende.
- **Mode portail** : la vidéo de l'autre lieu en plein écran.
- **Raccrocher** : termine l'appel.
- **Taille du portail** : réglages de l'image (voir plus bas).

Si vous quittez l'application, votre caméra et votre micro se coupent jusqu'à votre retour. Si le réseau est coupé plus de 10 secondes, l'appel se termine.

## Mode portail

C'est le mode à utiliser dans le diorama : seule la vidéo de l'autre lieu est affichée, en plein écran, et l'écran reste allumé.

| Geste | Effet |
| :--- | :--- |
| Toucher l'écran | Affiche ou masque les réglages. |
| Pincer ou écarter deux doigts | Réduit ou agrandit l'image. |
| Glisser | Déplace l'image agrandie. |
| Appui long, ou bouton retour | Quitte le mode portail (l'appel continue). |

## Régler l'image

Avec une lentille fisheye, l'image utile est un cercle au centre. Ces réglages servent à le faire remplir l'ouverture du boîtier :

- **Zoom** : agrandit l'image ;
- **Étirement horizontal** : élargit ou affine l'image ;
- **Décalage** : déplace l'image une fois zoomée ;
- **Remplir l'écran** : supprime les bandes noires ;
- **Réinitialiser** : revient à l'image d'origine.

Les réglages sont gardés d'un lancement à l'autre : réglez-les une fois pour votre boîtier.

## Installer le diorama

1. Clipsez la lentille sur la caméra frontale. Le bouton **Test caméra**, en bas de l'écran d'accueil, montre votre propre caméra pour bien la centrer.
2. Placez le téléphone dans le boîtier, écran vers la pièce, et branchez le chargeur.
3. Lancez l'appel, passez en **Mode portail** et réglez l'image.

## Problèmes courants

| Problème | Que faire |
| :--- | :--- |
| La connexion échoue en réseau local | Vérifiez que les deux téléphones sont sur le même réseau et l'adresse saisie. Sinon, utilisez un point d'accès ou Tailscale. |
| L'autre appareil apparaît « app fermée » | L'application doit être ouverte et à l'écran sur l'autre téléphone. Appuyez sur **Actualiser**. |
| « clé refusée » | La clé Tailscale a expiré : appuyez sur **Changer la clé** et créez-en une nouvelle. |
| L'autre ne vous entend pas | Appuyez sur **Activer le micro**, et vérifiez l'autorisation Micro. |
| Pas d'image chez l'autre | Vérifiez l'autorisation Caméra, et que l'application est à l'écran. |
| L'appel se coupe tout seul | Le réseau a été coupé plus de 10 secondes. Rapprochez-vous du Wi-Fi. |

En cas de problème, le bouton **Ouvrir ▲** de la barre **Console**, en bas de l'écran d'accueil, affiche le journal de l'application : joignez-le si vous signalez un bug.
