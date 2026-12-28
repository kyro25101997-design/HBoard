package com.hboard.handwriting
import java.io.Closeable
import java.util.concurrent.Executors
data class HandwritingCandidate(val text:String,val score:Float)
/** Adapter facade for TFLite/ONNX Mobile; no model weights are bundled in this source baseline. */
class HandwritingClassifier(private val backend:Backend?=null):Closeable{
 interface Backend:Closeable{fun infer(strokes:List<Stroke>,topK:Int):List<HandwritingCandidate>}
 private val worker=Executors.newSingleThreadExecutor()
 fun classify(strokes:List<Stroke>,topK:Int=5,callback:(Result<List<HandwritingCandidate>>)->Unit){
  worker.execute{try{require(strokes.isNotEmpty()&&strokes.none{it.isEmpty()}){"Empty or invalid strokes"};callback(Result.success(backend?.infer(strokes,topK.coerceIn(1,20)).orEmpty()))}catch(t:Throwable){callback(Result.failure(t))}}
 }
 override fun close(){runCatching{backend?.close()};worker.shutdownNow()}
}
