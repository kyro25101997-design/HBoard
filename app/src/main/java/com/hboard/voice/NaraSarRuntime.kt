package com.hboard.voice
/** Adapter boundary: HF repository artifacts are inspected, not assumed to be TFLite/ONNX. */
class NaraSarRuntime(private val adapter:Adapter?=null):AutoCloseable{
 interface Adapter:AutoCloseable{fun transcribe(pcm16:ShortArray,sampleRate:Int):String}
 data class ModelStatus(val ready:Boolean,val message:String)
 fun inspectLocalArtifacts(config:Boolean,vocab:Boolean,weights:Boolean):ModelStatus{
  if(!config||!vocab||!weights)return ModelStatus(false,"Model artifacts incomplete")
  return ModelStatus(adapter!=null,if(adapter==null)"No compatible on-device adapter installed" else "Ready")
 }
 fun transcribe(pcm:ShortArray,sampleRate:Int=16000)=adapter?.transcribe(pcm,sampleRate)?:throw IllegalStateException("No compatible nara-sar runtime")
 override fun close(){runCatching{adapter?.close()}}
}
