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
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import androidx.glance.text.TextStyle

// 1. The key to store advice in the phone's memory
val adviceKey = stringPreferencesKey("saved_bad_advice")

// 2. The visual layout of the widget
class BadAdviceWidget : GlanceAppWidget() {

    // Tell the widget it has memory now
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val currentAdvice = prefs[adviceKey] ?: "Need Terrible Advice?"

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(day = androidx.compose.ui.graphics.Color.White, night = androidx.compose.ui.graphics.Color.DarkGray))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Text(
                    text = currentAdvice,
                    style = TextStyle(
                        color = ColorProvider(
                            day = androidx.compose.ui.graphics.Color.Black,
                            night = androidx.compose.ui.graphics.Color.White
                        )
                    )
                )

                Text(
                    text = "[ Generate New Advice ]",
                    style = TextStyle(
                        color = ColorProvider(
                            day = androidx.compose.ui.graphics.Color(0xFF6200EE),
                            night = androidx.compose.ui.graphics.Color(0xFFBB86FC)
                        )
                    ),
                    modifier = GlanceModifier
                        .padding(top = 16.dp)
                        .clickable(onClick = actionRunCallback<GenerateAdviceCallback>())
                )
            }
        }
    }
}

// 3. The Broadcast Receiver that tells the phone the widget exists
class BadAdviceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BadAdviceWidget()
}

// 4. The invisible background helper
class GenerateAdviceCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {

        val badAdviceList = listOf(
            "Use your toaster while taking a bath to save time.",
            "Tell your boss exactly what you think of them.",
            "Cut your own bangs, it always looks great.",
            "Put metal in the microwave to charge your phone fast."
        )
        val newAdvice = badAdviceList.random()

        // Save the new advice to the widget's memory
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[adviceKey] = newAdvice
        }

        BadAdviceWidget().update(context, glanceId)
    }
}