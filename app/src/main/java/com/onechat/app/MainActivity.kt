package com.onechat.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.onechat.app.auth.AuthScreen
import com.onechat.app.auth.AuthViewModel
import com.onechat.app.connect.ConnectScreen
import com.onechat.app.push.PushTarget
import com.onechat.app.ui.theme.OnechatTheme

class MainActivity : ComponentActivity() {
    private lateinit var auth: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        auth = ViewModelProvider(this)[AuthViewModel::class.java]
        acceptNotificationIntent(intent)
        setContent {
            OnechatTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val account = auth.account
                    if (account == null) AuthScreen(auth) else ConnectScreen(auth, account.name)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        acceptNotificationIntent(intent)
    }

    private fun acceptNotificationIntent(received: Intent) {
        val target = PushTarget.from(received) ?: return
        setIntent(Intent(this, MainActivity::class.java))
        auth.acceptPush(target)
    }

    override fun onStart() {
        super.onStart()
        auth.setForeground(true)
    }

    override fun onStop() {
        auth.setForeground(false)
        super.onStop()
    }
}
