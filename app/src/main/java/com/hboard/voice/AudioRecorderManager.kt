package com.hboard.voice
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.util.concurrent.atomic.AtomicBoolean
/** Caller must obtain RECORD_AUDIO permission through SettingsActivity before start. */
class AudioRecorderManager(private val sampleRate:Int=16000,private val onPcm:(ShortArray)->Unit){
 private var recorder:AudioRecord?=null;private val running=AtomicBoolean(false)
 fun start():Boolean{
  if(running.get())return true
  val min=AudioRecord.getMinBufferSize(sampleRate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);if(min<=0)return false
  val r=AudioRecord(MediaRecorder.AudioSource.MIC,sampleRate,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,maxOf(min,sampleRate/2))
  if(r.state!=AudioRecord.STATE_INITIALIZED){r.release();return false}
  recorder=r;running.set(true);r.startRecording()
  Thread({val buf=ShortArray(1024);try{while(running.get()){val n=r.read(buf,0,buf.size);if(n>0)onPcm(buf.copyOf(n))}}finally{release(r)}},"HBoardAudio").start()
  return true
 }
 fun stop(){running.set(false);runCatching{recorder?.stop()};release(recorder)}
 @Synchronized private fun release(expected:AudioRecord?=recorder){if(expected!=null){if(recorder===expected)recorder=null;runCatching{expected.release()}}}
}
