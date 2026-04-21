package com.aiautochat

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.Session
import com.aiautochat.screens.MainScreen

class AiChatSession : Session() {

    override fun onCreateScreen(intent: Intent): Screen =
        MainScreen(carContext)
}
