package com.hboard.handwriting
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View
class HandwritingCanvasView(context:Context,private val changed:(List<Stroke>)->Unit):View(context){
 var multiStrokeTimeoutMs=600L
 private val paint=Paint(3).apply{style=Paint.Style.STROKE;strokeWidth=7f;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND}
 private val paths=mutableListOf<Path>();private val strokes=mutableListOf<MutableList<StrokePoint>>();private var active:Path?=null
 override fun onDraw(c:Canvas){super.onDraw(c);paths.forEach{c.drawPath(it,paint)};active?.let{c.drawPath(it,paint)}}
 override fun onTouchEvent(e:MotionEvent):Boolean{when(e.actionMasked){
  MotionEvent.ACTION_DOWN->{active=Path().apply{moveTo(e.x,e.y)};strokes.add(mutableListOf(StrokePoint(e.x,e.y,e.eventTime,e.pressure)));invalidate();return true}
  MotionEvent.ACTION_MOVE->{val p=active?:return false;for(i in 0 until e.historySize){val x=e.getHistoricalX(i);val y=e.getHistoricalY(i);p.lineTo(x,y);strokes.last().add(StrokePoint(x,y,e.getHistoricalEventTime(i),e.getHistoricalPressure(i)))};p.lineTo(e.x,e.y);strokes.last().add(StrokePoint(e.x,e.y,e.eventTime,e.pressure));invalidate();return true}
  MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{active?.let{paths.add(it)};active=null;changed(strokes.map{it.toList()});invalidate();return true}
 };return true}
 fun clearStrokes(){paths.clear();strokes.clear();active=null;invalidate();changed(emptyList())}
 fun snapshot():List<Stroke> = strokes.map{it.toList()}
}
