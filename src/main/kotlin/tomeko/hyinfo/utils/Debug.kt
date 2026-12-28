package tomeko.hyinfo.utils

import tomeko.hyinfo.config.HyInfoConfig

import org.slf4j.Logger
import org.slf4j.LoggerFactory

object Debug {
    private val LOGGER: Logger = LoggerFactory.getLogger(Constants.MOD_ID)

    fun log(message: String) {
        if (!HyInfoConfig.debugModeEnabled) return

        forceLog(message)
    }

    fun forceLog(message: String) {
        LOGGER.info("[${Constants.MOD_NAME}] $message")
    }
}