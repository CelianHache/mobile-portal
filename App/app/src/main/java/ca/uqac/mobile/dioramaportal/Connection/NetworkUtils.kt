package ca.uqac.mobile.dioramaportal.Connection

import kotlinx.coroutines.delay
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket

/** Petits utilitaires réseau, sans état. */
object NetworkUtils {

    private const val BIND_ATTEMPTS = 20
    private const val BIND_RETRY_MS = 500L

    /** Adresses IPv4 locales, avec le nom de l'interface : « 100.84.12.3 (tun0) ». */
    fun localAddresses(): List<String> = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { nif ->
                nif.inetAddresses.toList()
                    .filterIsInstance<Inet4Address>()
                    .map { "${it.hostAddress} (${nif.name})" }
            }
    }.getOrDefault(emptyList())

    /**
     * Ouvre un port d'écoute. Le port peut être encore tenu un instant par l'instance
     * précédente (activité relancée avant que l'ancienne soit fermée) : on réessaie quelques
     * secondes au lieu d'abandonner. Null si [stop] devient vrai ou si le port reste pris.
     */
    suspend fun bindWithRetry(port: Int, stop: () -> Boolean, log: (String) -> Unit): ServerSocket? {
        repeat(BIND_ATTEMPTS) { attempt ->
            if (stop()) return null
            try {
                return ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(port))
                }
            } catch (e: Exception) {
                if (attempt == BIND_ATTEMPTS - 1) log("Erreur serveur : port $port indisponible (${e.message})")
                delay(BIND_RETRY_MS)
            }
        }
        return null
    }
}
