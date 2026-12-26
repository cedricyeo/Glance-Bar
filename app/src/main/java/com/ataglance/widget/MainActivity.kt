package com.ataglance.widget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.ataglance.widget.ui.AtAGlanceSettingsScreen
import com.ataglance.widget.ui.SettingsViewModel
import com.ataglance.widget.ui.theme.AtAGlanceTheme

class MainActivity : ComponentActivity() {

    private val viewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AtAGlanceTheme {
                AtAGlanceSettingsScreen(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onPermissionChanged()
    }
}
