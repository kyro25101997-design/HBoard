package com.hboard.core
import android.text.InputType
import android.view.inputmethod.EditorInfo
enum class InputMode { MYANMAR_UNICODE, ENGLISH, SYMBOLS }
class InputStateController {
 var mode=InputMode.MYANMAR_UNICODE; private set
 var composingText=""; private set
 var activeEditorInfo:EditorInfo?=null; private set
 var sensitiveField=false; private set
 val loggingAllowed get()=!sensitiveField
 val clipboardHistoryAllowed get()=!sensitiveField
 val voiceAllowed get()=!sensitiveField
 val cloudHooksAllowed get()=!sensitiveField
 fun updateEditor(info:EditorInfo?){activeEditorInfo=info;sensitiveField=isSensitiveField(info);if(sensitiveField)composingText=""}
 fun setMode(value:InputMode){mode=value}
 fun setComposing(value:String){composingText=if(sensitiveField)"" else value}
 fun clearComposing(){composingText=""}
 companion object {
  @JvmStatic fun isSensitiveField(info:EditorInfo?):Boolean {
   if(info==null)return false
   val cls=info.inputType and InputType.TYPE_MASK_CLASS
   val v=info.inputType and InputType.TYPE_MASK_VARIATION
   return when(cls){
    InputType.TYPE_CLASS_TEXT -> v==InputType.TYPE_TEXT_VARIATION_PASSWORD || v==InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD || v==InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
    InputType.TYPE_CLASS_NUMBER -> v==InputType.TYPE_NUMBER_VARIATION_PASSWORD
    else -> false
   }
  }
 }
}
