package com.alinawazcode.kunmit.blocking

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import com.alinawazcode.kunmit.core.DayLedger
import com.alinawazcode.kunmit.ui.KunmitViewModel
import com.alinawazcode.kunmit.ui.formatSeconds
import com.alinawazcode.kunmit.ui.theme.CommitGateMark
import com.alinawazcode.kunmit.ui.theme.Daymark
import com.alinawazcode.kunmit.ui.theme.KunmitTheme

class BlockActivity : ComponentActivity() {
    private val viewModel by lazy { ViewModelProvider(this)[KunmitViewModel::class.java] }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val ledger by viewModel.ledger.collectAsState()
            val github by viewModel.githubState.collectAsState()
            KunmitTheme {
                BlockScreen(
                    ledger = ledger,
                    checking = github.busy,
                    syncMessage = github.message,
                    goHome = ::goHome,
                    returnToApp = ::finish,
                    useEmergency = { viewModel.useEmergency { finish() } },
                    checkCommits = { viewModel.syncGitHub { earned -> if (earned) finish() } },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDay()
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
    ledger: DayLedger, checking: Boolean, syncMessage: String?,
    goHome: () -> Unit, returnToApp: () -> Unit, useEmergency: () -> Unit,
    checkCommits: () -> Unit,
) {
    BackHandler { goHome() }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 27.dp, vertical = 42.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CommitGateMark(size = 62.dp)
        Spacer(Modifier.height(24.dp))
        Text(if (ledger.remainingSeconds > 0) "Your break is ready." else "A pause is due.",
            fontFamily = FontFamily.Serif, fontSize = 29.sp, fontWeight = FontWeight.Bold,
            color = Daymark.ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(202.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val inset = 18.dp.toPx()
                drawArc(Daymark.line, 145f, 250f, false,
                    topLeft = Offset(inset, inset), size = Size(size.width - inset * 2, size.height - inset * 2),
                    style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
            }
            Text(formatSeconds(ledger.remainingSeconds), fontFamily = FontFamily.Serif,
                fontSize = 45.sp, fontWeight = FontWeight.Bold, color = Daymark.ink)
        }
        Text(if (ledger.remainingSeconds > 0) "Time is available again." else "No time is available today.",
            color = Daymark.muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        if (ledger.remainingSeconds == 0) {
            Text("A qualifying commit will add 10 minutes.", color = Daymark.ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(22.dp))
            Button(onClick = checkCommits, enabled = !checking,
                modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Daymark.blush, contentColor = Daymark.ink)) {
                Text(if (checking) "Checking GitHub…" else "I just pushed")
            }
            if (syncMessage != null) {
                Spacer(Modifier.height(8.dp))
                Text(syncMessage, color = Daymark.muted, textAlign = TextAlign.Center, fontSize = 12.sp)
            }
            Spacer(Modifier.height(14.dp))
            if (!ledger.emergencyUsed) {
                Button(onClick = useEmergency, modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Daymark.coral)) {
                    Text("Use emergency  ·  5 min", color = androidx.compose.ui.graphics.Color.White)
                }
                Spacer(Modifier.height(10.dp))
            } else {
                Text("Today's emergency unlock has been used.", color = Daymark.muted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(14.dp))
            }
        } else {
            Button(onClick = returnToApp, modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(18.dp)) { Text("Return to app") }
            Spacer(Modifier.height(10.dp))
        }
        OutlinedButton(onClick = goHome, modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(18.dp)) { Text("Go home") }
    }
}
