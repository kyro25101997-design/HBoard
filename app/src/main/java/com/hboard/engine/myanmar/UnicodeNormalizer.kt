package com.hboard.engine.myanmar
/** Conservative cleanup; never reorder marks in an existing Myanmar cluster. */
object UnicodeNormalizer {
 private val invisible=setOf('\u200B','\u200C','\u200D','\uFEFF')
 fun normalize(input:String):String {
  val out=StringBuilder(input.length);var previous='\u0000'
  input.filterNot{it in invisible}.forEach { ch ->
   val mark=ch in '\u102B'..'\u103E' || ch in '\u1056'..'\u1059'
   if(!(mark && ch==previous))out.append(ch)
   previous=ch
  }
  return out.toString()
 }
}
