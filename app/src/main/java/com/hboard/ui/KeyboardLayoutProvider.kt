package com.hboard.ui
import android.content.Context
import org.json.JSONObject
data class KeyboardLayout(val id:String,val locale:String,val rows:List<List<String>>)
class KeyboardLayoutProvider(private val context:Context) {
 fun myanmarStandard():KeyboardLayout {
  val root=JSONObject(context.assets.open("layouts/myanmar_standard_4row.json").bufferedReader().use{it.readText()})
  val a=root.getJSONArray("rows")
  val rows=(0 until a.length()).map{i->val r=a.getJSONArray(i);(0 until r.length()).map{r.getString(it)}}
  return KeyboardLayout(root.getString("id"),root.getString("locale"),rows)
 }
 fun englishQwertyStub()=KeyboardLayout("english_qwerty","en_US",listOf(listOf("q","w","e","r","t","y","u","i","o","p"),listOf("a","s","d","f","g","h","j","k","l"),listOf("Shift","z","x","c","v","b","n","m","Backspace"),listOf("?123","Voice","Space","Enter")))
}
