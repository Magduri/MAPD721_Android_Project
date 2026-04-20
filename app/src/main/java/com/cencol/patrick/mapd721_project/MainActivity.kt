/*
 * Course: MAPD721 – Samsung Advanced Android Development
 * Team Project - Winter 2026
 * Team Members:
 * - Yung Pak Hong Patrick
 * - Iffat Ara Magduri
 * - Deinma Iyalla
 */

package com.cencol.patrick.mapd721_project

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cencol.patrick.mapd721_project.model.BadAdviceUiState
import com.cencol.patrick.mapd721_project.model.WidgetState
import com.cencol.patrick.mapd721_project.ui.theme.MAPD721_ProjectTheme
import com.cencol.patrick.mapd721_project.viewmodel.BadAdviceViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MAPD721_ProjectTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainAppWithWarning()
                }
            }
        }
    }
}

@Composable
fun MainAppWithWarning() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }
    var hasAcceptedWarning by remember {
        mutableStateOf(prefs.getBoolean("has_accepted_warning", false))
    }
    var showWarningDialog by remember { mutableStateOf(!hasAcceptedWarning) }

    if (showWarningDialog) {
        AlertDialog(
            onDismissRequest = { },
            title = {
                Text(
                    text = "⚠️ ENTERTAINMENT PURPOSE ONLY ⚠️",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                Column {
                    Text(
                        text = "This app generates intentionally terrible and satirical advice.",
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Text(
                        text = "• For entertainment purposes only",
                        fontSize = 14.sp,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                    Text(
                        text = "• Do not follow any advice given",
                        fontSize = 14.sp,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                    Text(
                        text = "• Use at your own risk",
                        fontSize = 14.sp,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        prefs.edit().putBoolean("has_accepted_warning", true).apply()
                        showWarningDialog = false
                    }
                ) {
                    Text("Accept & Continue")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        android.os.Process.killProcess(android.os.Process.myPid())
                    }
                ) {
                    Text("Exit")
                }
            }
        )
    } else {
        BadAdviceScreen()
    }
}

