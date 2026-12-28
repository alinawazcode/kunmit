package com.alinawazcode.kunmit.blocking

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.alinawazcode.kunmit.core.DayLedger
import com.alinawazcode.kunmit.ui.KunmitViewModel
import com.alinawazcode.kunmit.ui.formatSeconds

class BlockActivity : ComponentActivity() {
    private val viewModel by lazy { ViewModelProvider(this)[KunmitViewModel::class.java] }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val ledger by viewModel.ledger.collectAsState()
            BlockScreen(
                ledger = ledger,
                goHome = ::goHome,
                returnToApp = ::finish,
                useEmergency = { viewModel.useEmergency { finish() } },
            )
        }
    }

    private fun goHome() {
        val home = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(home)
        finish()
    }
}

@Composable
private fun BlockScreen(
    ledger: DayLedger,
    goHome: () -> Unit,
    returnToApp: () -> Unit,
    useEmergency: () -> Unit,
) {
    BackHandler(enabled = true) { goHome() }
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Time is up", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "You have ${formatSeconds(ledger.remainingSeconds)} of today's shared time left.",
                    modifier = Modifier.padding(vertical = 24.dp),
                    textAlign = TextAlign.Center,
                )
                if (ledger.remainingSeconds > 0) {
                    Button(onClick = returnToApp) { Text("Return to app") }
                } else if (!ledger.emergencyUsed) {
                    Button(onClick = useEmergency) { Text("Use 5-minute emergency unlock") }
                }
                Button(onClick = goHome) { Text("Go home") }
            }
        }
    }
}
