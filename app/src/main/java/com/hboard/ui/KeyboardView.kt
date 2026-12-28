package com.hboard.ui
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
class KeyboardView(context:Context,private val onKey:(String)->Unit):LinearLayout(context){
 init{
  orientation=VERTICAL;setPadding(4,4,4,4);setBackgroundColor(Color.rgb(24,29,36))
  val rows=listOf(listOf("ဆ","တ","န","မ","အ","ပ","က","င","သ","စ","ဟ"),listOf("ေ","ျ","ိ","်","ါ","့","ြ","ု","ူ","း"),listOf("Shift","ဖ","ထ","ခ","လ","ဘ","ယ","ဝ","Backspace"),listOf("မြန်မာ","EN","?123","Voice","Space","Enter"))
  rows.forEach{row->val line=LinearLayout(context).apply{orientation=HORIZONTAL;gravity=Gravity.CENTER}
   row.forEach{label->line.addView(Button(context).apply{text=label;isAllCaps=false;textSize=14f;setTextColor(Color.WHITE);setBackgroundColor(if(label=="Enter")Color.rgb(48,112,210)else Color.rgb(48,57,68));setOnClickListener{onKey(label)};layoutParams=LayoutParams(0,52,if(label=="Space")2.5f else 1f).apply{setMargins(2,2,2,2)}})}
   addView(line,LayoutParams(LayoutParams.MATCH_PARENT,LayoutParams.WRAP_CONTENT))
  }
 }
}
