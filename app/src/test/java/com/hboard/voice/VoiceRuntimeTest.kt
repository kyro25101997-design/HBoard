package com.hboard.voice
import org.junit.Assert.*
import org.junit.Test
class VoiceRuntimeTest{
 @Test fun missingModelReportsNotReady(){assertFalse(NaraSarRuntime().inspectLocalArtifacts(false,false,false).ready)}
 @Test fun missingRuntimeFailsClearly(){val result=runCatching{NaraSarRuntime().transcribe(shortArrayOf(1))};assertTrue(result.isFailure)}
}
