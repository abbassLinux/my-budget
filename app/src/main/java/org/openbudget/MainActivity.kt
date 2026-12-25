package org.openbudget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import org.openbudget.ui.BudgetApp
import android.content.res.Configuration
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val preferences = getSharedPreferences("preferences", MODE_PRIVATE)
        val language = preferences.getString("language", Locale.getDefault().language).orEmpty()
        val locale = if (language == "en" || language == "ar") Locale(language) else Locale.getDefault()
        Locale.setDefault(locale)
        val config = Configuration(resources.configuration)
        config.setLocale(locale)
        resources.updateConfiguration(config, resources.displayMetrics)
        super.onCreate(savedInstanceState)
        setContent {
            BudgetApp(
                dao = (application as BudgetApplication).database.budgetDao(),
                contentResolver = contentResolver,
                initialAddTransaction = intent.getBooleanExtra("open_add_transaction", false)
            )
        }
    }
}
