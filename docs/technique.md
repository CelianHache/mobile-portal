# Documentation technique

Ce document explique comment TeleDiorama 180 fonctionne : organisation du code, connexion entre les appareils, appel vidéo, compilation et contribution. Le détail de l'implémentation est dans les commentaires du code.

## Sommaire

- [Vue d'ensemble](#vue-densemble)
- [Organisation du code](#organisation-du-code)
- [Architecture](#architecture)
- [Protocole de connexion](#protocole-de-connexion)
- [Découverte via Tailscale](#découverte-via-tailscale)
- [Appel vidéo](#appel-vidéo)
- [Forme du portail](#forme-du-portail)
- [Arrière-plan et fermeture](#arrière-plan-et-fermeture)
- [Données stockées](#données-stockées)
- [Sécurité](#sécurité)
- [Compiler l'application](#compiler-lapplication)
- [Tests](#tests)
- [Limites connues](#limites-connues)
- [Contribuer](#contribuer)

## Vue d'ensemble

Deux instances de l'application se connectent directement, sans serveur, en deux temps :

1. Une **liaison TCP** sur le port 47800 sert à la mise en relation : demande et acceptation de l'appel, échange des messages nécessaires à WebRTC, annonces de présence.
2. Une fois l'appel accepté, **WebRTC** établit un flux audio et vidéo pair-à-pair chiffré. Il n'y a pas de serveur STUN ni TURN : les deux appareils doivent pouvoir se joindre directement, sur le même réseau local ou via un VPN comme Tailscale.

| Élément | Technologie |
| :--- | :--- |
| Langage | Kotlin, coroutines |
| Interface | Jetpack Compose, Material 3 |
| Vidéo et audio | WebRTC (bibliothèque communautaire `io.github.webrtc-sdk:android`) |
| Android | 7.0 (API 24) minimum |

Les versions exactes des dépendances sont dans [`App/gradle/libs.versions.toml`](../App/gradle/libs.versions.toml).

## Organisation du code

Le projet Gradle est dans le dossier `App/`, avec un seul module, `app`.

```
App/app/src/main/java/ca/uqac/mobile/dioramaportal/
├── MainActivity.kt              Activité unique : permissions, cycle de vie, pop-ups, mode portail
├── VideoCall.kt                 Appel WebRTC : caméra, micro, connexion pair-à-pair
├── PortalShape.kt               Recadrage et étirement de l'image reçue
├── Connection/
│   ├── PeerLink.kt              Liaison TCP : écoute, demande d'appel, signalisation, présence
│   └── TailscaleDirectory.kt    Liste des appareils via l'API Tailscale, test de présence
├── ViewModel/
│   └── CallViewModel.kt         Relie les composants, survit aux rotations, écoute le VPN
├── Screen/
│   ├── ConnectScreen.kt         Accueil : onglets Réseau local / Tailscale, console
│   └── CallScreen.kt            Appel, mode portail, test caméra, réglages et gestes
├── Log/
│   ├── AppLog.kt                Journal en mémoire et dans un fichier
│   └── LogList.kt               Affichage du journal
└── ui/theme/                    Thème Material 3
```

## Architecture

```mermaid
flowchart TB
    subgraph UI[Interface]
        MA[MainActivity]
        CS[ConnectScreen]
        CA[CallScreen / PortalScreen]
    end
    VM[CallViewModel]
    PL[PeerLink<br/>TCP 47800]
    VC[VideoCall<br/>WebRTC]
    TD[TailscaleDirectory]
    LOG[AppLog]
    API[(API Tailscale)]
    PEER[[Autre appareil]]

    MA --> VM
    CS --> VM
    CA --> VM
    VM --> PL
    VM --> VC
    VM --> TD
    PL -- "appel ouvert / fermé, messages reçus" --> VC
    VC -- "messages à envoyer (JSON)" --> PL
    PL -- "HELLO / BYE reçus" --> TD
    TD -- HTTPS --> API
    TD -- "PING / HELLO / BYE" --> PEER
    PL <-- "REQUEST, ACCEPT, signalisation" --> PEER
    VC <-- "audio, vidéo (chiffrés)" --> PEER
    PL --> LOG
    VC --> LOG
    TD --> LOG
```

`CallViewModel` crée et relie les trois composants principaux. Comme c'est un `ViewModel`, la liaison et l'appel survivent aux rotations de l'écran : seule l'activité est recréée.

## Protocole de connexion

Chaque instance écoute en TCP sur le port **47800**. Le protocole est textuel : **une ligne par message**.

### Premier message d'une connexion entrante

L'appareil qui reçoit une connexion lit la première ligne et agit selon son contenu :

| Premier message | Réponse | Suite |
| :--- | :--- | :--- |
| `PING` | `PONG` si l'application est à l'écran, `AWAY` sinon | Connexion fermée. |
| `HELLO` | aucune | L'expéditeur annonce que son application vient de passer à l'écran. Connexion fermée. |
| `BYE` | aucune | L'expéditeur annonce que son application passe en arrière-plan ou se ferme. Connexion fermée. |
| `REQUEST <nom>` | `ACCEPT`, `REJECT` ou `BUSY` | Demande d'appel, voir ci-dessous. `<nom>` est le modèle du téléphone. |
| autre chose | aucune | Connexion fermée et ignorée. |

### Demande d'appel

```mermaid
sequenceDiagram
    participant A as Appelant
    participant B as Appelé
    A->>B: connexion TCP au port 47800
    A->>B: REQUEST Pixel 8
    Note over B: Pop-up « Demande de connexion »<br/>refus automatique après 30 s
    alt Accepté
        B->>A: ACCEPT
        Note over A,B: Session ouverte, A est l'initiateur
        A->>B: {"type":"offer", ...}
        B->>A: {"type":"answer", ...}
        A-->>B: {"type":"ice", ...} (dans les deux sens)
    else Refusé ou délai dépassé
        B->>A: REJECT
    else Déjà en appel ou demande en cours
        B->>A: BUSY
    else Annulé par l'appelant
        A--xB: fermeture du socket
        Note over B: La pop-up se ferme
    end
```

La caméra et WebRTC ne démarrent qu'après l'acceptation. L'appelé ne traite qu'une demande à la fois.

### Messages pendant l'appel

Après `ACCEPT`, le même socket reste ouvert pendant tout l'appel. Une ligne qui commence par `{` est un message JSON pour WebRTC ; les autres lignes sont du texte ajouté au journal. Fermer le socket, d'un côté ou de l'autre, termine l'appel.

| `type` | Champs | Sens |
| :--- | :--- | :--- |
| `offer` | `sdp` | Initiateur vers appelé |
| `answer` | `sdp` | Appelé vers initiateur |
| `ice` | `sdpMid`, `sdpMLineIndex`, `candidate` | Les deux sens |

## Découverte via Tailscale

Une application Android ne peut pas demander la liste des appareils à l'application Tailscale, et la découverte réseau classique (mDNS) ne traverse pas le VPN. `TailscaleDirectory` interroge donc l'[API Tailscale](https://tailscale.com/api) avec la clé de l'utilisateur pour obtenir la liste des appareils et leurs adresses.

Pour savoir sur quels appareils l'application est ouverte, il envoie `PING` à chacun : seul `PONG` compte comme « app ouverte ». Ensuite, les applications se préviennent entre elles avec `HELLO` et `BYE` quand elles passent à l'écran ou en arrière-plan, ce qui met la liste à jour sans rappeler l'API. La liste est aussi rechargée quand le VPN de l'appareil s'active.

## Appel vidéo

`VideoCall` regroupe tout ce qui touche à WebRTC :

- **Vidéo** : caméra frontale en 960×720 à 30 images/s. Le format 4:3 garde tout le cercle d'une lentille fisheye.
- **Audio** : micro avec annulation d'écho, son sur le haut-parleur. Le micro est coupé au début de chaque appel.
- **Affichage** : la vidéo reçue n'est pas inversée en miroir, pour l'effet de fenêtre ; notre propre caméra, en petit, l'est.
- **Perte de liaison** : si la connexion est coupée plus de 10 secondes, l'appel est terminé.

## Forme du portail

`PortalShape` recadre et étire la vidéo reçue avant de l'afficher, pour adapter le cercle de la lentille fisheye à l'ouverture du boîtier :

| Réglage | Plage | Rôle |
| :--- | :--- | :--- |
| `zoom` | 1 à 4 | Agrandit l'image sans la déformer. |
| `stretch` | 0,25 à 4 | Étire l'image horizontalement. |
| `offsetX`, `offsetY` | -1 à 1 | Déplace la partie visible quand l'image est zoomée. |

Les gestes et les curseurs modifient les mêmes réglages, qui sont enregistrés d'un lancement à l'autre.

## Arrière-plan et fermeture

- **Application en arrière-plan** : la caméra et le micro se coupent, mais l'appel reste ouvert. L'application envoie `BYE` aux autres et répond `AWAY` aux `PING`. Au retour à l'écran, tout reprend et elle envoie `HELLO`.
- **Fermeture de l'application** : l'appel est terminé et les autres appareils reçoivent `BYE`.
- Pendant un appel, l'écran reste allumé.

## Données stockées

| Données | Emplacement | Sauvegarde Android |
| :--- | :--- | :--- |
| Clé d'API Tailscale | Préférences `tailscale` | Exclue |
| Forme du portail | Préférences `portal` | Incluse |
| Journal | `Android/data/ca.uqac.mobile.dioramaportal/files/app.log` | Non |

Aucune donnée n'est envoyée à un tiers, à part les appels à l'API Tailscale (avec la clé de l'utilisateur) et le modèle du téléphone, envoyé à l'appareil appelé avec la demande d'appel.

## Sécurité

- **Audio et vidéo** : chiffrés de bout en bout par WebRTC.
- **Signalisation** : en clair et sans authentification. Une personne capable d'intercepter le trafic sur le même réseau pourrait s'interposer. Utilisez l'application sur un réseau de confiance, ou via Tailscale, qui chiffre tout le trafic.
- **Accord de l'appelé** : un appareil ne peut pas démarrer un appel ni ouvrir la caméra d'un autre sans acceptation.

Pour signaler une faille, ouvrez une issue sans détails exploitables et demandez un moyen de contact privé.

## Compiler l'application

### Prérequis

- [Android Studio](https://developer.android.com/studio) récent, avec le SDK Android 37.
- Le démon Gradle demande un JDK 25. Gradle le télécharge tout seul s'il n'est pas installé.

### Avec Android Studio

Ouvrez le dossier **`App/`**, et non la racine du dépôt : c'est là que se trouvent `settings.gradle.kts` et le wrapper Gradle. Si vous ouvrez la racine, Android Studio ne reconnaît pas le projet Android.

### En ligne de commande

Depuis `App/` :

```bash
./gradlew assembleDebug
```

Sous Windows, utilisez `gradlew.bat`. L'APK est produit dans `App/app/build/outputs/apk/debug/`. Pour l'installer sur un téléphone branché en débogage USB :

```bash
./gradlew installDebug
```

Le build `release` n'a pas de configuration de signature dans le dépôt : ajoutez la vôtre, sans jamais committer la clé.

## Tests

```bash
./gradlew testDebugUnitTest
```

Les tests unitaires (`App/app/src/test/`) couvrent les calculs de `PortalShape`. Le reste (liaison, WebRTC, interface) se teste à la main sur deux appareils. Le protocole des tests avec des utilisateurs est dans [tests_utilisabilite.md](tests_utilisabilite.md).

Le lint Android :

```bash
./gradlew lintDebug
```

## Limites connues

- Pas de découverte automatique sur le réseau local (mDNS) : il faut saisir l'adresse IP.
- Pas de STUN ni de TURN : sans réseau commun ni VPN, les appareils ne peuvent pas se joindre.
- La correction optique de la lentille fisheye (projection hémisphérique) n'est pas implémentée : l'image est seulement recadrée et étirée.
- Pas de reconnexion automatique après une coupure : l'appel est terminé après 10 s de perte de liaison.
- Signalisation non chiffrée et non authentifiée, voir [Sécurité](#sécurité).
- Un message de signalisation mal formé envoyé par un appareil connecté peut faire planter l'application.
- L'interface est en français, avec des textes écrits directement dans le code plutôt que dans `strings.xml`.

## Contribuer

1. Ouvrez une issue pour discuter d'un changement important avant de le coder.
2. Créez une branche depuis `main`, puis une pull request.
3. Vérifiez que `./gradlew assembleDebug testDebugUnitTest lintDebug` passe, et testez l'appel sur deux appareils si vous touchez à la liaison ou à WebRTC.
4. Suivez le style existant : Kotlin officiel, commentaires en français qui expliquent le pourquoi.
5. Ne committez ni clé, ni fichier `local.properties`, ni dossier `.idea/`.

En contribuant, vous acceptez que votre code soit distribué sous la licence [GPL-3.0-or-later](../LICENSE) du projet.
