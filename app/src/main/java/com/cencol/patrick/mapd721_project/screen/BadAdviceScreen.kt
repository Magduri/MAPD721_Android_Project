/*
 * Course: MAPD721 – Samsung Advanced Android Development
 * Team Project - Winter 2026
 * Team Members:
 * - Yung Pak Hong Patrick
 * - Iffat Ara Magduri
 * - Deinma Iyalla
 */

package com.cencol.patrick.mapd721_project

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


enum class WidgetState {
    START, QUOTE_SHOWING, ORIGIN_SHOWING
}


@Composable
fun BadAdviceScreen() {
    var currentState by remember { mutableStateOf(WidgetState.START) }
    var currentQuote by remember { mutableStateOf("") }
    var currentOrigin by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Terrible Advice Generator",
            fontSize = 24.sp,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        if (currentState != WidgetState.START) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = currentQuote,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (currentState == WidgetState.ORIGIN_SHOWING) {
                        Divider(modifier = Modifier.padding(vertical = 12.dp))
                        Text(
                            text = "Origin Story:",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Text(
                            text = currentOrigin,
                            fontSize = 16.sp,
                            fontStyle = FontStyle.Italic
                        )
                    }
                }
            }
        }

        when (currentState) {
            WidgetState.START -> {
                Button(onClick = {
                    currentQuote = "If your car makes a weird noise, just turn up the radio."
                    currentState = WidgetState.QUOTE_SHOWING
                }) {
                    Text("Generate Bad Advice")
                }
            }

            WidgetState.QUOTE_SHOWING -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    OutlinedButton(onClick = {
                        currentQuote = "Save time by cooking your toast in the shower."
                        currentState = WidgetState.QUOTE_SHOWING
                    }) {
                        Text("Another Quote")
                    }

                    Button(onClick = {
                        currentOrigin = "Originally whispered by a sleep-deprived raccoon."
                        currentState = WidgetState.ORIGIN_SHOWING
                    }) {
                        Text("Explain Origin")
                    }
                }
            }

            WidgetState.ORIGIN_SHOWING -> {
                Button(onClick = {
                    currentQuote = "Always borrow money from friends to pay off other friends."
                    currentState = WidgetState.QUOTE_SHOWING
                }) {
                    Text("Generate Another Bad Quote")
                }
            }
        }
    }
}