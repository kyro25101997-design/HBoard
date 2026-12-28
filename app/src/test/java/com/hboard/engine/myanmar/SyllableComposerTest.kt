package com.hboard.engine.myanmar
import org.junit.Assert.*
import org.junit.Test
class SyllableComposerTest{
 @Test fun preservesMyanmarSequence(){val c=SyllableComposer();assertEquals("မြန်မာ",c.append("မြန်မာ"))}
 @Test fun preservesStackedConsonant(){val c=SyllableComposer();c.append("က");c.append("္");c.append("က");assertEquals("က္က",c.composing)}
 @Test fun backspaceDeletesCluster(){val c=SyllableComposer();c.append("ကိ");assertEquals("",c.deleteClusterOrChar())}
 @Test fun emptyBackspaceSafe(){assertEquals("",SyllableComposer().deleteClusterOrChar())}
}
