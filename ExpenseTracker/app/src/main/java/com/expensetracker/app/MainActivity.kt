package com.expensetracker.app

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.expensetracker.app.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { App() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(vm: ExpenseViewModel = viewModel()) {
    var tab by remember { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r[Manifest.permission.READ_SMS] == true) vm.sync()
    }
    LaunchedEffect(Unit) { launcher.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.POST_NOTIFICATIONS)) }
    val tabs = listOf("Home" to "🏠", "Charts" to "📊", "Spending" to "🧾", "AI" to "💬", "Settings" to "⚙️")
    Scaffold(bottomBar = {
        NavigationBar { tabs.forEachIndexed { i, (label, icon) ->
            NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Text(icon) }, label = { Text(label) }) } }
    }) { pad ->
        Surface(Modifier.padding(pad)) {
            when (tab) { 0 -> HomeScreen(vm); 1 -> AnalyticsScreen(vm); 2 -> TransactionsScreen(vm); 3 -> ChatScreen(vm); else -> SettingsScreen(vm) }
        }
    }
}
