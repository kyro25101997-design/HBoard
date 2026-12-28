package com.hboard.voice
import com.hboard.controllers.VoiceController
import com.hboard.core.InputStateController
import com.hboard.engine.myanmar.UnicodeNormalizer
class VoiceRecognitionService(private val stateGuard:InputStateController,private val recorder:AudioRecorderManager,private val runtime:NaraSarRuntime):VoiceController{
 @Volatile private var current=VoiceController.State.IDLE
 override fun start():Boolean{if(!stateGuard.voiceAllowed){current=VoiceController.State.ERROR;return false};val ok=recorder.start();current=if(ok)VoiceController.State.LISTENING else VoiceController.State.ERROR;return ok}
 override fun stop(){recorder.stop();if(current==VoiceController.State.LISTENING)current=VoiceController.State.PROCESSING}
 override fun state()=current
 fun commitTranscript(text:String,commit:(String)->Unit){if(stateGuard.sensitiveField){current=VoiceController.State.ERROR;return};commit(UnicodeNormalizer.normalize(text));current=VoiceController.State.IDLE}
 fun fail(){recorder.stop();current=VoiceController.State.ERROR}
 fun close(){recorder.stop();runtime.close();current=VoiceController.State.IDLE}
}
