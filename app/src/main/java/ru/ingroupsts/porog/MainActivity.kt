package ru.ingroupsts.porog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ru.ingroupsts.porog.data.PairsBank
import ru.ingroupsts.porog.data.SharedPrefsSessionRepository
import ru.ingroupsts.porog.ui.PorogApp
import ru.ingroupsts.porog.ui.PorogViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: PorogViewModel by viewModels {
        viewModelFactory {
            initializer {
                val pairs = runCatching { PairsBank.load(applicationContext) }.getOrDefault(emptyList())
                PorogViewModel(
                    repository = SharedPrefsSessionRepository(applicationContext),
                    pairs = pairs,
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PorogApp(viewModel)
        }
    }
}
