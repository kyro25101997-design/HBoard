package com.hboard.ui
import android.content.Context
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
class CandidateBarView(context:Context,private val onCandidate:(String)->Unit):HorizontalScrollView(context){
 private val row=LinearLayout(context).apply{orientation=LinearLayout.HORIZONTAL}
 init{addView(row)}
 fun submitCandidates(values:List<String>){row.removeAllViews();values.take(8).forEach{v->row.addView(TextView(context).apply{text=v;textSize=18f;setPadding(16,8,16,8);setOnClickListener{onCandidate(v)}})}}
}
