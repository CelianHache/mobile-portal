package ca.uqac.mobile.dioramaportal

import android.Manifest
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import ca.uqac.mobile.dioramaportal.Connection.PeerLink
import ca.uqac.mobile.dioramaportal.Screen.CallScreen
import ca.uqac.mobile.dioramaportal.Screen.ConnectScreen
import ca.uqac.mobile.dioramaportal.Screen.PortalScreen
import ca.uqac.mobile.dioramaportal.ViewModel.CallViewModel
import ca.uqac.mobile.dioramaportal.ui.theme.DioramaPortalTheme
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    // Survit à la rotation : le socket et l'appel ne sont pas recréés.
    private val vm: CallViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Les boutons de volume règlent le volume de l'appel, pas celui des sonneries.
        volumeControlStream = AudioManager.STREAM_VOICE_CALL
        if (savedInstanceState == null) requestPermissions()
        lifecycleScope.launch {
            combine(vm.link.status, vm.portalMode, vm.testMode) { status, portal, test ->
                status == PeerLink.Status.CONNECTED || portal || test
            }.collect { keepOn ->
                if (keepOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
        setContent {
            DioramaPortalTheme {
                val status by vm.link.status.collectAsState()
                val portal by vm.portalMode.collectAsState()
                val test by vm.testMode.collectAsState()
                when {
                    test -> PortalScreen(vm, onExit = { vm.stopTest() }, test = true)
                    portal -> PortalScreen(vm, onExit = { vm.portalMode.value = false })
                    else -> Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                        if (status == PeerLink.Status.CONNECTED) {
                            CallScreen(vm, Modifier.padding(innerPadding))
                        } else {
                            ConnectScreen(vm, Modifier.padding(innerPadding))
                        }
                    }
                }
                val request by vm.link.incoming.collectAsState()
                request?.let { r ->
                    AlertDialog(
                        onDismissRequest = { },        // pas de fermeture en touchant à côté : il faut répondre
                        title = { Text("Demande de connexion") },
                        text = { Text("${vm.tailscale.nameOf(r.from) ?: r.name} (${r.from}) veut ouvrir un appel vidéo.") },
                        confirmButton = { TextButton(onClick = { vm.link.acceptIncoming() }) { Text("Accepter") } },
                        dismissButton = { TextButton(onClick = { vm.link.rejectIncoming() }) { Text("Refuser") } },
                    )
                }
                val calling by vm.link.calling.collectAsState()
                calling?.let { host ->
                    AlertDialog(
                        onDismissRequest = { },        // seul le bouton ferme la pop-up
                        title = { Text("Demande envoyée") },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                                Spacer(Modifier.width(16.dp))
                                Text("En attente de la réponse de $host…")
                            }
                        },
                        confirmButton = { TextButton(onClick = { vm.link.cancelRequest() }) { Text("Annuler") } },
                    )
                }
            }
        }
    }

    /**
     * Mode portail : barres système masquées, orientation verrouillée
     * (le téléphone est fixe dans son boîtier).
     */
    private fun applyPortalMode(on: Boolean) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        if (on) {
            bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(WindowInsetsCompat.Type.systemBars())
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
        } else {
            bars.show(WindowInsetsCompat.Type.systemBars())
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    /** De retour sur l'app : la caméra repart et l'autre appareil revoit l'image. */
    override fun onStart() {
        super.onStart()
        vm.call.resumeCamera()
        vm.setAppVisible(true) // HELLO : les autres nous revoient
    }

    /**
     * L'app passe en arrière-plan (accueil, autre app, écran éteint) : on arrête d'envoyer
     * des images, mais la connexion reste ouverte.
     * Pas pendant une rotation : onStop est aussi appelé quand l'activité est recréée.
     */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            vm.call.pauseCamera()
            vm.setAppVisible(false) // BYE : les autres ne nous voient plus
        }
    }


    override fun onDestroy() {
        if (isFinishing) vm.link.disconnect()
        super.onDestroy()
    }

    private val permissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (result[Manifest.permission.CAMERA] == false) {
                Toast.makeText(this, "Sans la caméra, l'autre appareil ne recevra pas d'image", Toast.LENGTH_LONG).show()
            }
            if (result[Manifest.permission.RECORD_AUDIO] == false) {
                Toast.makeText(this, "Sans le micro, l'autre appareil ne vous entendra pas", Toast.LENGTH_LONG).show()
            }
            if (result[LOCAL_NETWORK] == false) {
                Toast.makeText(
                    this,
                    "Sans l'accès au réseau local, seule la connexion via Tailscale fonctionne",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    /** Caméra + réseau local (Android 17 bloque le trafic vers le réseau local sans cette permission). */
    private fun requestPermissions() {
        val wanted = buildList {
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= 37) add(LOCAL_NETWORK)
        }.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (wanted.isNotEmpty()) permissionRequest.launch(wanted.toTypedArray())
    }

    private companion object {
        const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
    }
}
