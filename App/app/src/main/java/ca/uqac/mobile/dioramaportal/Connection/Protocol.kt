package ca.uqac.mobile.dioramaportal.Connection

/**
 * Protocole texte entre deux apps : une connexion TCP sur [PORT], un message par ligne.
 *
 * Premier message d'une connexion entrante :
 * - [PING] : test de présence, réponse [PONG] (app à l'écran) ou [AWAY] (en arrière-plan) ;
 * - [HELLO] / [BYE] : annonce de présence, sans réponse ;
 * - `REQUEST <nom>` : demande d'appel, réponse [ACCEPT], [REJECT] ou [BUSY].
 *
 * Après ACCEPT, la connexion reste ouverte pour la signalisation WebRTC (lignes JSON).
 */
object Protocol {
    const val PORT = 47800

    /** Test de présence : l'app répond [PONG] sans ouvrir de session. */
    const val PING = "PING"
    const val PONG = "PONG"
    /** Réponse au PING quand l'app tourne mais n'est pas à l'écran. */
    const val AWAY = "AWAY"

    const val REQUEST = "REQUEST"
    const val ACCEPT = "ACCEPT"
    const val REJECT = "REJECT"
    const val BUSY = "BUSY"

    /** Annonces de présence, envoyées aux autres appareils sans attendre de réponse. */
    const val HELLO = "HELLO"
    const val BYE = "BYE"
}
