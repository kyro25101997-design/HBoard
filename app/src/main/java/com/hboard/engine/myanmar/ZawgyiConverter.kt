package com.hboard.engine.myanmar
/** Optional, potentially lossy conversion boundary. Core composition is always Unicode. */
interface ZawgyiConverter {
 data class Result(val text:String,val warning:String?="Conversion may be non-lossless")
 fun toUnicode(input:String):Result
}
