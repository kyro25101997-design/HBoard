package com.hboard.handwriting
import org.junit.Assert.*
import org.junit.Test
class StrokePreprocessorTest{
 @Test fun resamplesAndCenters(){val input=listOf(listOf(StrokePoint(10f,10f,0,1f),StrokePoint(20f,20f,10,1f)));val out=StrokePreprocessor.normalize(input,8);assertEquals(8,out[0].size);assertTrue(out.flatten().all{it.x in -1f..1f&&it.y in -1f..1f})}
 @Test fun rejectsEmptyAndNaN(){assertTrue(StrokePreprocessor.normalize(emptyList()).isEmpty());assertTrue(StrokePreprocessor.normalize(listOf(emptyList())).isEmpty());assertTrue(StrokePreprocessor.normalize(listOf(listOf(StrokePoint(Float.NaN,0f,0,1f)))).isEmpty())}
}
