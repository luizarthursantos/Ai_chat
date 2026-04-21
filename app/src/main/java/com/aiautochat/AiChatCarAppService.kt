package com.aiautochat

import androidx.car.app.CarAppService
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator

class AiChatCarAppService : CarAppService() {

    override fun onCreateSession(): Session = AiChatSession()

    override fun createHostValidator(): HostValidator =
        HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
}
