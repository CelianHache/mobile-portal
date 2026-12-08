# TeleDiorama 180

Application Android libre de téléprésence : deux téléphones, posés chacun dans un petit boîtier (le « diorama »), forment une fenêtre ouverte entre deux lieux. Chaque appareil filme sa pièce avec sa caméra frontale et envoie l'image et le son en temps réel à l'autre, qui l'affiche en plein écran comme si on regardait à travers une vitre.

Aucun serveur n'est nécessaire : les deux téléphones se parlent directement, sur le même réseau local ou à travers [Tailscale](https://tailscale.com) pour relier deux lieux éloignés.

## Fonctionnalités

- Appel vidéo et audio bidirectionnel en pair-à-pair (WebRTC), sans serveur ni compte.
- Connexion par adresse IP sur le même Wi-Fi ou point d'accès.
- Liste des appareils de votre réseau Tailscale, avec ceux dont l'application est ouverte.
- Demande de connexion à accepter ou refuser : aucun appareil ne peut ouvrir la caméra d'un autre sans son accord.
- **Mode portail** : la vidéo de l'autre lieu seule, en plein écran, écran toujours allumé.
- Réglage de la forme du portail (zoom, étirement, décalage, aux doigts ou par curseurs), pensé pour une lentille fisheye 180° clipsée sur la caméra.
- Micro coupé par défaut au début de chaque appel.
- Raccrochage automatique dès que la liaison avec l'autre appareil est perdue.
- Console de diagnostic intégrée.

## Matériel

- 2 téléphones Android 7.0 (API 24) ou plus récents, avec caméra frontale.
- En option : 2 lentilles fisheye 180° à clipser sur la caméra frontale, 2 boîtiers en carton qui encadrent l'écran, 2 chargeurs (l'appel tourne en continu).

## Installation

Aucune version compilée n'est publiée pour l'instant : compilez l'application depuis les sources (voir la [documentation technique](docs/technique.md#compiler-lapplication)), puis installez-la sur les deux téléphones.

Pour relier deux lieux éloignés, installez aussi l'application [Tailscale](https://tailscale.com/download) sur les deux téléphones, connectés au même compte.

## Documentation

- [Guide d'utilisation](docs/utilisateur.md) : installer le diorama, appeler, régler le portail, résoudre les problèmes courants.
- [Documentation technique](docs/technique.md) : architecture, protocole de connexion, compilation, contribution.
- [Description du projet](docs/project_description.md) : objectifs et choix de conception d'origine.
- [Tests d'utilisabilité](docs/tests_utilisabilite.md) : protocole des tests menés avec des utilisateurs.

## Sécurité et vie privée

- La vidéo et le son sont chiffrés de bout en bout (DTLS-SRTP de WebRTC) et ne passent par aucun serveur.
- La signalisation (mise en relation des deux appareils) passe en clair, sans authentification, sur le port TCP 47800. Une personne sur le même réseau pourrait l'intercepter ou la modifier. Utilisez l'application sur un réseau de confiance ou à travers Tailscale, qui chiffre tout le trafic.
- La clé d'API Tailscale reste sur le téléphone et est exclue des sauvegardes Android.
- L'application écrit un journal (adresses IP, noms d'appareils, événements de connexion) dans `Android/data/ca.uqac.mobile.dioramaportal/files/app.log`. Il ne quitte pas le téléphone.

Plus de détails dans la [documentation technique](docs/technique.md#sécurité).

## Contribuer

Les issues et les pull requests sont les bienvenues. Lisez la section [Contribuer](docs/technique.md#contribuer) de la documentation technique avant de proposer une modification.

## Auteurs

- Noah Hilaire
- Célian Hache

Projet réalisé dans le cadre du cours d'informatique mobile de l'UQAC.

## Licence

TeleDiorama 180 est un logiciel libre distribué sous la licence [GNU General Public License v3.0 ou ultérieure](LICENSE) (GPL-3.0-or-later). Vous pouvez l'utiliser, l'étudier, le modifier et le redistribuer, à condition que toute version redistribuée, modifiée ou non, reste sous la même licence et que son code source reste disponible.

L'application utilise des bibliothèques distribuées sous leurs propres licences, compatibles avec la GPL-3.0 : WebRTC ([BSD-3-Clause](https://webrtc.googlesource.com/src/+/main/LICENSE)) et AndroidX / Jetpack Compose ([Apache 2.0](https://www.apache.org/licenses/LICENSE-2.0)).
