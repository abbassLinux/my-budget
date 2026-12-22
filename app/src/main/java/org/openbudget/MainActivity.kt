package org.openbudget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import org.openbudget.ui.BudgetApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BudgetApp(
                dao = (application as BudgetApplication).database.budgetDao(),
                contentResolver = contentResolver
            )
        }
    }
}
