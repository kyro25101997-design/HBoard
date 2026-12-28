package com.hboard.handwriting
import kotlin.math.*
data class StrokePoint(val x:Float,val y:Float,val timeMs:Long,val pressure:Float)
typealias Stroke=List<StrokePoint>
object StrokePreprocessor{
 fun normalize(strokes:List<Stroke>,samplesPerStroke:Int=24):List<Stroke>{
  if(samplesPerStroke<2||strokes.isEmpty()||strokes.any{it.isEmpty()})return emptyList()
  val all=strokes.flatten();if(all.any{!it.x.isFinite()||!it.y.isFinite()||!it.pressure.isFinite()})return emptyList()
  val minX=all.minOf{it.x};val maxX=all.maxOf{it.x};val minY=all.minOf{it.y};val maxY=all.maxOf{it.y}
  val extent=max(maxX-minX,max(maxY-minY,1e-4f))
  val scale=2f/extent;val cx=(minX+maxX)/2;val cy=(minY+maxY)/2
  return strokes.map{s->
   if(s.size==1)return@map List(samplesPerStroke){s[0].copy(x=0f,y=0f)}
   val d=FloatArray(s.size);for(i in 1 until s.size)d[i]=d[i-1]+hypot(s[i].x-s[i-1].x,s[i].y-s[i-1].y)
   val total=d.last();if(total<=1e-5f)return@map List(samplesPerStroke){s.first().copy(x=0f,y=0f)}
   List(samplesPerStroke){k->val target=total*k/(samplesPerStroke-1);var j=1;while(j<d.lastIndex&&d[j]<target)j++;val f=((target-d[j-1])/(d[j]-d[j-1]).coerceAtLeast(1e-5f)).coerceIn(0f,1f);val a=s[j-1];val b=s[j];StrokePoint(((a.x+(b.x-a.x)*f-cx)*scale).coerceIn(-1f,1f),((a.y+(b.y-a.y)*f-cy)*scale).coerceIn(-1f,1f),(a.timeMs+(b.timeMs-a.timeMs)*f).toLong(),(a.pressure+(b.pressure-a.pressure)*f).coerceIn(0f,1f))}
  }
 }
}
