package com.hboard.controllers
interface VoiceController {
 enum class State { IDLE, LISTENING, PROCESSING, ERROR }
 fun start():Boolean
 fun stop()
 fun state():State
}
