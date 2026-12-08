package com.din.fitness

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.din.fitness.ui.components.PrivacyPolicyDialog
import com.din.fitness.ui.navigation.DinAppRoot
import com.din.fitness.ui.theme.DinTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        val container = (application as DinApplication).container

        setContent {
            DinTheme {
                val privacyAccepted by container.preferences.privacyAccepted
                    .collectAsStateWithLifecycle(initialValue = true)
                val scope = rememberCoroutineScope()

                DinAppRoot(container = container)

                if (!privacyAccepted) {
                    PrivacyPolicyDialog(
                        onAccept = {
                            scope.launch { container.preferences.acceptPrivacy() }
                        }
                    )
                }
            }
        }
    }
}
