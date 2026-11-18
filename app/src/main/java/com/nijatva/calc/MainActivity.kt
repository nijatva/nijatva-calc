package com.nijatva.calc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nijatva.calc.ui.CalcScreen
import com.nijatva.calc.ui.CalcTheme
import com.nijatva.signature.Signature
import com.nijatva.signature.SignatureTheme

/**
 * The one activity. Everything the calculator does happens in Compose; the only other
 * screens are the two the suite shares with every Nijatva app, opened as intents.
 *
 * <p>No permissions, no services, no receivers: the app has nothing to run in the
 * background and nothing to talk to.
 */
class MainActivity : ComponentActivity() {

    /**
     * Bumped in [onResume], which is what makes a theme or accent picked in the shared
     * Appearance screen show up on the keypad when the user comes back.
     */
    private var themeVersion by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Dark unless the device or the user says otherwise: this is an app opened at a
        // counter at night as often as at a desk. Seeded, never forced — a later choice
        // in Appearance wins, because seedDefault only writes when nothing is stored.
        SignatureTheme.seedDefault(this, SignatureTheme.DARK, SignatureTheme.GREEN)

        setContent {
            val version = themeVersion
            key(version) {
                CalcTheme {
                    val calculator: CalcViewModel = viewModel()
                    CalcScreen(
                        vm = calculator,
                        onOpenAppearance = { startActivity(Signature.appearance(this)) },
                        onOpenDeveloper = { startActivity(Signature.developer(this)) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        themeVersion++
    }
}
