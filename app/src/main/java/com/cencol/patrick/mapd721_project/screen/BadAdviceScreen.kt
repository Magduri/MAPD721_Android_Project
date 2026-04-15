/*
 * Course: MAPD721 – Samsung Advanced Android Development
 * Team Project - Winter 2026
 * Team Members:
 * - Yung Pak Hong Patrick
 * - Iffat Ara Magduri
 * - Deinma Iyalla
 */

package com.cencol.patrick.mapd721_project

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.graphics.Color

enum class WidgetState {
    START, QUOTE_SHOWING, ORIGIN_SHOWING
}

@Composable
fun BadAdviceScreen() {
    var currentState by remember { mutableStateOf(WidgetState.START) }
    var currentQuote by remember { mutableStateOf("") }
    var currentOrigin by remember { mutableStateOf("") }
    var isFavorite by remember { mutableStateOf(false) }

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
            modifier = Modifier.padding(bottom = 32.dp),
            color = MaterialTheme.colorScheme.primary
        )

        // --- START OF THE 'IF' BLOCK ---
        if (currentState != WidgetState.START) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
                    .animateContentSize(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = currentQuote,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = {
                            // Partner will add Bluetooth Logic here
                        }) {
                            Icon(Icons.Filled.Share, contentDescription = "Share via Bluetooth")
                        }
                        IconButton(onClick = {
                            isFavorite = !isFavorite // Toggles the heart visually
                            // Partner will add Database Save Logic here
                        }) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = "Save to Favorites",
                                tint = if (isFavorite) Color.Red else LocalContentColor.current
                            )
                        }
                    } // Closes Row

                    // The Origin Story Animation
                    AnimatedVisibility(
                        visible = currentState == WidgetState.ORIGIN_SHOWING,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column {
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
                } // Closes Column inside Card
            } // Closes Card
        } // <--- THIS WAS THE MISSING BRACKET! It now properly closes the 'if' block.
        // --- END OF THE 'IF' BLOCK ---

        // --- START OF THE BUTTONS ---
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
                        isFavorite = false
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
                    isFavorite = false
                    currentQuote = "Always borrow money from friends to pay off other friends."
                    currentState = WidgetState.QUOTE_SHOWING
                }) {
                    Text("Generate Another Bad Quote")
                }
            }
        }
    }
}