package com.unmute.app

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.unmute.app.navigation.UnmuteNavHost
import com.unmute.app.ui.theme.UnmuteTheme

class MainActivity : ComponentActivity() {

    private val localNetworkPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    /**
     * Makes every screen DESIGN_WIDTH_DP wide with the default font size, so the layout looks the same
     * on all phones. Done here (not in Compose) so dialogs and bottom sheets follow it too.
     */
    override fun attachBaseContext(newBase: Context) {
        val config = Configuration(newBase.resources.configuration)
        config.densityDpi = config.densityDpi * config.smallestScreenWidthDp / DESIGN_WIDTH_DP
        config.fontScale = 1f
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestLocalNetworkAccess()
        setContent {
            UnmuteTheme {
                UnmuteNavHost()
            }
        }
    }

    private fun requestLocalNetworkAccess() {
        if (Build.VERSION.SDK_INT < LOCAL_NETWORK_SDK) return
        if (checkSelfPermission(ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED) return
        localNetworkPermission.launch(ACCESS_LOCAL_NETWORK)
    }

    private companion object {
        const val DESIGN_WIDTH_DP = 411
        const val LOCAL_NETWORK_SDK = 37
        const val ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
    }
}
