package shuzuko.home

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import shuzuko.home.domain.model.User
import shuzuko.home.ui.navigation.AppNavGraph
import shuzuko.home.ui.navigation.Screen
import shuzuko.home.ui.screens.auth.LoginScreen
import shuzuko.home.ui.screens.auth.LoginViewModel
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import shuzuko.home.domain.model.AppThemeMode
import shuzuko.home.ui.theme.ShuzukoHomeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs = ShuzukoApplication.instance.preferencesManager
            val themeMode by prefs.themeModeFlow.collectAsState()

            val isSystemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            ShuzukoHomeTheme(darkTheme = isDark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val initialUser = prefs.currentUserFlow.value
                    val startDestination = remember {
                        if (initialUser != null && initialUser.displayName.isNotBlank()) {
                            Screen.Home.route
                        } else {
                            Screen.Login.route
                        }
                    }

                    AppNavGraph(startDestination = startDestination)
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0E17)
@Composable
fun LoginScreenPreview() {
    ShuzukoHomeTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            // Preview placeholder
        }
    }
}
