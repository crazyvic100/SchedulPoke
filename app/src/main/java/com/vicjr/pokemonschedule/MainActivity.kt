package com.vicjr.pokemonschedule
import android.app.*
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

data class Task(var day:Int,var title:String,var start:Int,var end:Int,var done:Boolean=false)
class MainActivity: Activity(){
  private lateinit var root: LinearLayout
  private var weekStart: Calendar = sundayOf(Calendar.getInstance())
  private val tasks = mutableListOf<Task>()
  private val colors = intArrayOf(0xFFFFCB05.toInt(),0xFFFF6B35.toInt(),0xFF42A5F5.toInt(),0xFF66BB6A.toInt(),0xFFAB47BC.toInt(),0xFFEF5350.toInt(),0xFF26C6DA.toInt())
  private val names = arrayOf("Sunday","Monday","Tuesday","Wednesday","Thursday","Friday","Saturday")
  override fun onCreate(b:Bundle?){ super.onCreate(b); load(); build() }
  private fun sundayOf(c:Calendar):Calendar{ val x=c.clone() as Calendar; x.set(Calendar.HOUR_OF_DAY,0);x.set(Calendar.MINUTE,0);x.set(Calendar.SECOND,0);x.set(Calendar.MILLISECOND,0); x.add(Calendar.DAY_OF_YEAR,-(x.get(Calendar.DAY_OF_WEEK)-1)); return x }
  private fun key():String=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(weekStart.time)
  private fun prefs()=getSharedPreferences("schedule",Context.MODE_PRIVATE)
  private fun load(){ tasks.clear(); val s=prefs().getString("week_"+key(),"[]")?:"[]"; val a=JSONArray(s); for(i in 0 until a.length()){val o=a.getJSONObject(i); tasks.add(Task(o.getInt("day"),o.getString("title"),o.getInt("start"),o.getInt("end"),o.optBoolean("done")))} }
  private fun save(){ val a=JSONArray(); tasks.forEach{val o=JSONObject();o.put("day",it.day);o.put("title",it.title);o.put("start",it.start);o.put("end",it.end);o.put("done",it.done);a.put(o)}; prefs().edit().putString("week_"+key(),a.toString()).apply() }
  private fun fmt(min:Int):String{ var h=min/60; val m=min%60; val ap=if(h<12)"AM" else "PM"; h%=12; if(h==0)h=12; return String.format("%d:%02d %s",h,m,ap) }
  private fun bg(color:Int,r:Float=36f):GradientDrawable{ val d=GradientDrawable(); d.setColor(color); d.cornerRadius=r; d.setStroke(4,Color.WHITE); return d }
  private fun tv(t:String,size:Float,bold:Boolean=false,color:Int=Color.BLACK):TextView{ val v=TextView(this); v.text=t; v.textSize=size; v.setTextColor(color); if(bold)v.setTypeface(null,Typeface.BOLD); return v }
  private fun btn(t:String,color:Int=0xFFEE1515.toInt()):Button{ val b=Button(this); b.text=t; b.setTextColor(Color.WHITE); b.setTypeface(null,Typeface.BOLD); b.background=bg(color,60f); return b }
  private fun build(){
    val scroll=ScrollView(this); scroll.setBackgroundColor(0xFF87CEEB.toInt())
    root=LinearLayout(this); root.orientation=LinearLayout.VERTICAL; root.setPadding(28,36,28,48)
    val title=tv("⚡ Pokemon Weekly Schedule ⚡",26f,true,0xFF2A75BB.toInt()); title.gravity=Gravity.CENTER; root.addView(title)
    val fmtD=SimpleDateFormat("MMM d",Locale.US); val endC=weekStart.clone() as Calendar; endC.add(Calendar.DAY_OF_YEAR,6)
    val range=tv(fmtD.format(weekStart.time)+" – "+fmtD.format(endC.time)+", "+endC.get(Calendar.YEAR),18f,true); range.gravity=Gravity.CENTER; range.setPadding(0,16,0,16); root.addView(range)
    val nav=LinearLayout(this); nav.orientation=LinearLayout.HORIZONTAL
    val prev=btn("‹ Prev",0xFF2A75BB.toInt()); prev.setOnClickListener{weekStart.add(Calendar.DAY_OF_YEAR,-7);load();build()}
    val thisW=btn("This Week",0xFF66BB6A.toInt()); thisW.setOnClickListener{weekStart=sundayOf(Calendar.getInstance());load();build()}
    val next=btn("Next ›",0xFF2A75BB.toInt()); next.setOnClickListener{weekStart.add(Calendar.DAY_OF_YEAR,7);load();build()}
    listOf(prev,thisW,next).forEach{nav.addView(it,LinearLayout.LayoutParams(0,LinearLayout.LayoutParams.WRAP_CONTENT,1f))}
    root.addView(nav)
    val change=btn("📅 Change Dates"); change.setOnClickListener{
      DatePickerDialog(this,{_,y,m,d-> val c=Calendar.getInstance(); c.set(y,m,d); weekStart=sundayOf(c); load(); build()},weekStart.get(Calendar.YEAR),weekStart.get(Calendar.MONTH),weekStart.get(Calendar.DAY_OF_MONTH)).show() }
    root.addView(change)
    val copy=btn("Copy Last Week",0xFFAB47BC.toInt()); copy.setOnClickListener{ copyLastWeek() }; root.addView(copy)
    val today=sundayOf(Calendar.getInstance()).timeInMillis==weekStart.timeInMillis
    val todayIdx=Calendar.getInstance().get(Calendar.DAY_OF_WEEK)-1
    for(day in 0..6){
      val card=LinearLayout(this); card.orientation=LinearLayout.VERTICAL; card.background=bg(colors[day]); card.setPadding(28,24,28,24)
      val lp=LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,LinearLayout.LayoutParams.WRAP_CONTENT); lp.setMargins(0,28,0,0); card.layoutParams=lp
      val dc=weekStart.clone() as Calendar; dc.add(Calendar.DAY_OF_YEAR,day)
      val head=tv(names[day]+"  ·  "+fmtD.format(dc.time)+(if(today&&day==todayIdx)"  ⭐ TODAY" else ""),21f,true,Color.WHITE); card.addView(head)
      val dayTasks=tasks.filter{it.day==day}.sortedBy{it.start}
      if(dayTasks.isEmpty()) card.addView(tv("No tasks yet",15f,false,Color.WHITE))
      dayTasks.forEach{ t->
        val row=LinearLayout(this); row.orientation=LinearLayout.HORIZONTAL; row.setPadding(0,12,0,0)
        val cb=CheckBox(this); cb.isChecked=t.done; cb.setOnCheckedChangeListener{_,v->t.done=v;save()}
        val overnight=if(t.end<=t.start)" (+1 day)" else ""
        val label=tv(fmt(t.start)+" – "+fmt(t.end)+overnight+"\n"+t.title,16f,true,Color.WHITE)
        val del=btn("✕",0xFF333333.toInt()); del.setOnClickListener{tasks.remove(t);save();build()}
        row.addView(cb); row.addView(label,LinearLayout.LayoutParams(0,LinearLayout.LayoutParams.WRAP_CONTENT,1f)); row.addView(del); card.addView(row)
      }
      val add=btn("+ Add Task",0xFFFFFFFF.toInt()); add.setTextColor(Color.BLACK); add.setOnClickListener{addTask(day)}; card.addView(add)
      root.addView(card)
    }
    scroll.addView(root); setContentView(scroll)
  }
  private fun copyLastWeek(){
    val prevC=weekStart.clone() as Calendar; prevC.add(Calendar.DAY_OF_YEAR,-7)
    val s=prefs().getString("week_"+SimpleDateFormat("yyyy-MM-dd",Locale.US).format(prevC.time),"[]")?:"[]"
    val a=JSONArray(s); if(a.length()==0){Toast.makeText(this,"Last week has no tasks",Toast.LENGTH_SHORT).show();return}
    for(i in 0 until a.length()){val o=a.getJSONObject(i); tasks.add(Task(o.getInt("day"),o.getString("title"),o.getInt("start"),o.getInt("end"),false))}
    save(); build(); Toast.makeText(this,"Copied "+a.length()+" tasks",Toast.LENGTH_SHORT).show()
  }
  private fun addTask(day:Int){
    val layout=LinearLayout(this); layout.orientation=LinearLayout.VERTICAL; layout.setPadding(48,24,48,8)
    val input=EditText(this); input.hint="Task name"; layout.addView(input)
    var start=9*60; var end=10*60
    val sBtn=Button(this); val eBtn=Button(this)
    fun refresh(){ sBtn.text="Start: "+fmt(start); eBtn.text="End: "+fmt(end) }; refresh()
    sBtn.setOnClickListener{ TimePickerDialog(this,{_,h,m->start=h*60+m;refresh()},start/60,start%60,false).show() }
    eBtn.setOnClickListener{ TimePickerDialog(this,{_,h,m->end=h*60+m;refresh()},end/60,end%60,false).show() }
    layout.addView(sBtn); layout.addView(eBtn)
    layout.addView(tv("End in AM after a PM start = overnight, that's allowed.",13f))
    AlertDialog.Builder(this).setTitle(names[day]+" - Add Task").setView(layout)
      .setPositiveButton("Save"){_,_-> val t=input.text.toString().trim(); if(t.isNotEmpty()){tasks.add(Task(day,t,start,end));save();build()}}
      .setNegativeButton("Cancel",null).show()
  }
}
