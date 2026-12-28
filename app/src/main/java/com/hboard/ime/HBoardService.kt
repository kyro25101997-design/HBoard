package com.hboard.ime
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.hboard.core.*
import com.hboard.engine.myanmar.*
import com.hboard.ui.KeyboardView
class HBoardService:InputMethodService(){
 private val state=InputStateController();private val composer=SyllableComposer()
 override fun onCreateInputView():View=KeyboardView(this){handleKey(it)}
 override fun onStartInput(attribute:EditorInfo?,restarting:Boolean){super.onStartInput(attribute,restarting);state.updateEditor(attribute);composer.clear()}
 override fun onUpdateSelection(os:Int,oe:Int,ns:Int,ne:Int,cs:Int,ce:Int){super.onUpdateSelection(os,oe,ns,ne,cs,ce);if(ns!=os||ne!=oe){composer.clear();state.clearComposing()}}
 private fun handleKey(key:String){
  val ic:InputConnection=currentInputConnection?:return
  when(key){
   "Space"->{flush(ic);ic.commitText(" ",1)}
   "Backspace"->{val s=composer.deleteClusterOrChar();if(s.isEmpty())ic.deleteSurroundingText(1,0)else ic.setComposingText(s,1)}
   "Enter"->{flush(ic);val action=currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)?:0;if(action!=0)ic.performEditorAction(action)else ic.commitText("\n",1)}
   "မြန်မာ"->state.setMode(InputMode.MYANMAR_UNICODE)
   "EN"->state.setMode(InputMode.ENGLISH)
   "?123"->state.setMode(InputMode.SYMBOLS)
   else->{if(state.sensitiveField)ic.commitText(key,1)else{val s=composer.append(key);state.setComposing(s);ic.setComposingText(s,1)}}
  }
 }
 private fun flush(ic:InputConnection){val s=UnicodeNormalizer.normalize(composer.flush());state.clearComposing();if(s.isNotEmpty()){ic.finishComposingText();ic.commitText(s,1)}}
 override fun onFinishInput(){composer.clear();state.clearComposing();super.onFinishInput()}
}
