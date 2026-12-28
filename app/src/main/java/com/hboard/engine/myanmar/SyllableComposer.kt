package com.hboard.engine.myanmar
/** Preserves input order; safe backspace removes a Myanmar base with following marks. */
class SyllableComposer {
 private val b=StringBuilder()
 val composing get()=b.toString()
 fun append(s:String):String {b.append(s);return UnicodeNormalizer.normalize(b.toString())}
 fun replace(s:String){b.setLength(0);b.append(s)}
 fun flush():String {val s=UnicodeNormalizer.normalize(b.toString());b.setLength(0);return s}
 fun clear(){b.setLength(0)}
 fun deleteClusterOrChar():String {
  if(b.isEmpty())return ""
  var start=b.length-1
  if(Character.isLowSurrogate(b[start])&&start>0&&Character.isHighSurrogate(b[start-1]))start--
  val cp=b.codePointAt(start)
  if(cp in 0x102B..0x103E || cp in 0x1056..0x1059 || cp==0x1039 || cp==0x103A){
   while(start>0){val p=b.codePointBefore(start);if(p !in 0x102B..0x103E && p !in 0x1056..0x1059 && p!=0x1039 && p!=0x103A)break;start-=Character.charCount(p)}
   if(start>0){val p=b.codePointBefore(start);if(p in 0x1000..0x1021 || p in 0x1023..0x102A)start-=Character.charCount(p)}
  }
  b.delete(start,b.length);return b.toString()
 }
}
