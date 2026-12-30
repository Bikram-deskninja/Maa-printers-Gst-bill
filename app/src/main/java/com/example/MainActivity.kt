package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainApp
import com.example.ui.theme.MppBillingTheme
import com.example.viewmodel.BillingViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MppBillingTheme {
                val billingViewModel: BillingViewModel = viewModel(
                    factory = BillingViewModel.Factory(application)
                )
                MainApp(viewModel = billingViewModel)
            }
        }
    }
}
