package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.AgentConfig

class AgentPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("mobile_agent_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_API_KEY = "api_key"
        private const val KEY_MODEL = "model"
        private const val KEY_TEMPERATURE = "temperature"
        private const val KEY_AUTO_FIX = "auto_fix"
        private const val KEY_CONTINUOUS_MODE = "continuous_mode"
        private const val KEY_LOW_RAM_MODE = "low_ram_mode"
        private const val KEY_DEFAULT_ASSISTANT = "default_assistant"
    }

    fun loadConfig(): AgentConfig {
        return AgentConfig(
            baseUrl = prefs.getString(KEY_BASE_URL, "https://dark-cell-12ae.ffshehzadffff.workers.dev/v1")
                ?: "https://dark-cell-12ae.ffshehzadffff.workers.dev/v1",
            apiKey = prefs.getString(KEY_API_KEY, "sk-RL0ImWXErOYd39fzvk5OFLK0wWfeShToRjnFv2Kgv5bIMJKE")
                ?: "sk-RL0ImWXErOYd39fzvk5OFLK0wWfeShToRjnFv2Kgv5bIMJKE",
            model = prefs.getString(KEY_MODEL, "gpt-5.6-sol") ?: "gpt-5.6-sol",
            temperature = prefs.getFloat(KEY_TEMPERATURE, 0.4f),
            autoFixErrors = prefs.getBoolean(KEY_AUTO_FIX, true),
            continuousMode = prefs.getBoolean(KEY_CONTINUOUS_MODE, true),
            lowRamMode = prefs.getBoolean(KEY_LOW_RAM_MODE, true),
            defaultAssistantEnabled = prefs.getBoolean(KEY_DEFAULT_ASSISTANT, true)
        )
    }

    fun saveConfig(config: AgentConfig) {
        prefs.edit()
            .putString(KEY_BASE_URL, config.baseUrl.trim())
            .putString(KEY_API_KEY, config.apiKey.trim())
            .putString(KEY_MODEL, config.model.trim())
            .putFloat(KEY_TEMPERATURE, config.temperature)
            .putBoolean(KEY_AUTO_FIX, config.autoFixErrors)
            .putBoolean(KEY_CONTINUOUS_MODE, config.continuousMode)
            .putBoolean(KEY_LOW_RAM_MODE, config.lowRamMode)
            .putBoolean(KEY_DEFAULT_ASSISTANT, config.defaultAssistantEnabled)
            .apply()
    }
}
