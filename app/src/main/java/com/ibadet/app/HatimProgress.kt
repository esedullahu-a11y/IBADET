package com.ibadet.app

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal object HatimProgress {
    const val TURKEY = "Hatimlerim • Türkiye"
    const val LEGACY = "Hatimlerim"
    private const val ACTIVE = "hatim_active_format"
    private val legacyStarts = listOf(1,22,42,62,82,102,121,142,162,182,201,222,242,262,282,302,322,342,362,382,402,422,442,462,482,502,522,542,562,582,605)
    fun pages(turkey: Boolean, juz: Int): IntRange {
        require(juz in 1..30)
        return if(turkey) ((juz-1)*20+1)..(juz*20) else legacyStarts[juz-1] until legacyStarts[juz]
    }
    fun total(turkey: Boolean) = if(turkey) 600 else 604
    fun completedJuz(turkey: Boolean, read: Set<Int>) = (1..30).filter { pages(turkey,it).all { page -> page in read } }
    fun complete(turkey:Boolean,read:Set<Int>) = completedJuz(turkey,read).size==30
    private fun prefs(context:Context)=context.getSharedPreferences("ibadet_tracking",Context.MODE_PRIVATE)
    fun activeKey(context:Context)=prefs(context).getString(ACTIVE,LEGACY)?:LEGACY
    fun setActive(context:Context,turkey:Boolean) { prefs(context).edit().putString(ACTIVE,if(turkey) TURKEY else LEGACY).apply() }
    fun preferredTurkey(context:Context)=prefs(context).getString(ACTIVE,TURKEY)!=LEGACY
    fun archived(context:Context,key:String)=prefs(context).getInt("hatim_archived_"+key,0)
    fun last(context:Context,key:String)=prefs(context).getInt("hatim_last_"+key,0)
    fun setLast(context:Context,key:String,page:Int) { prefs(context).edit().putInt("hatim_last_"+key,page).apply() }
    fun archive(context:Context,key:String):Boolean {
        val p=prefs(context)
        val all=p.getStringSet("completed",emptySet()).orEmpty().toMutableSet()
        val read=all.mapNotNull { if(it.startsWith(key+":")) it.substringAfterLast(":").toIntOrNull() else null }.toSet()
        if(!complete(key==TURKEY,read)) return false
        val n=archived(context,key)+1
        val old=all.filter { it.startsWith(key+":") }
        all.removeAll(old.toSet())
        all.addAll(old.map { "Hatim arşiv "+key+" • "+n+":"+it.substringAfterLast(":") })
        return p.edit().putStringSet("completed",all).putInt("hatim_archived_"+key,n).putInt("hatim_last_"+key,0).commit()
    }
}

@Composable
internal fun HatimTrackingScreen(context:Context, isDone:(String,Int)->Boolean, onToggle:(String,Int)->Unit, onArchived:()->Unit, onBack:()->Unit) {
    var turkey by remember { mutableStateOf(HatimProgress.preferredTurkey(context)) }
    var juz by remember { mutableIntStateOf(0) }
    val key=if(turkey) HatimProgress.TURKEY else HatimProgress.LEGACY
    var last by remember(key) { mutableIntStateOf(HatimProgress.last(context,key)) }
    val read=(1..HatimProgress.total(turkey)).filter { isDone(key,it) }.toSet()
    val completed=HatimProgress.completedJuz(turkey, read)
    val full=completed.size==30
    val otherKey=if(turkey) HatimProgress.LEGACY else HatimProgress.TURKEY
    val otherRead=(1..HatimProgress.total(!turkey)).filter { isDone(otherKey,it) }.toSet()
    val totalHatims=HatimProgress.archived(context,key)+HatimProgress.archived(context,otherKey)+(if(full) 1 else 0)+(if(HatimProgress.complete(!turkey,otherRead)) 1 else 0)
    val lastJuz=if(last==0) 0 else (1..30).firstOrNull { last in HatimProgress.pages(turkey,it) } ?:0
    val lastLocal=if(lastJuz==0) 0 else last-HatimProgress.pages(turkey,lastJuz).first+1
    LaunchedEffect(turkey) { HatimProgress.setActive(context,turkey); AllahDhikrWidgetProvider.refreshAll(context) }
    BackHandler(enabled=juz!=0) { juz=0 }
    Column(Modifier.fillMaxSize().padding(10.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
        CustomSettingsHeader(if(juz==0) "HATİMLERİM" else juz.toString()+". CÜZ") { if(juz>0) juz=0 else onBack() }
        if(juz==0) {
            WorshipSummary(context,"Hatimlerim","Genel",totalHatims,0,lastJuz to lastLocal)
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                Text("TAMAMLANAN CÜZLERİM: "+completed.size+"/30",Modifier.weight(1f),fontWeight=FontWeight.Bold,fontSize=11.sp)
                TextButton(onClick={turkey=!turkey}) { Text(if(turkey) "ESKİ 604 SAYFA" else "TÜRKİYE 600 SAYFA",fontSize=10.sp) }
            }
            if(!turkey) Text("ÖNCEKİ 604 SAYFA KAYITLARIM",fontSize=11.sp)
            if(full) Button(onClick={if(HatimProgress.archive(context,key)){last=0;onArchived();AllahDhikrWidgetProvider.refreshAll(context)}},modifier=Modifier.fillMaxWidth()) { Text("YENİ HATİM") }
        } else Text("TAMAMLANAN SAYFALARIM: "+HatimProgress.pages(turkey,juz).count { it in read }+"/"+HatimProgress.pages(turkey,juz).count(),fontSize=12.sp,fontWeight=FontWeight.Bold)
        val entries=if(juz==0) (1..30).toList() else HatimProgress.pages(turkey,juz).toList()
        LazyVerticalGrid(columns=GridCells.Fixed(5),modifier=Modifier.weight(1f).testTag("hatim-grid"),horizontalArrangement=Arrangement.spacedBy(5.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            items(entries,key={it}) { value ->
                val done=if(juz==0) value in completed else value in read
                val label=if(juz==0) value.toString()+". CÜZ" else (value-HatimProgress.pages(turkey,juz).first+1).toString()+". SAYFA"
                Box(Modifier.height(56.dp).background(if(done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,RoundedCornerShape(9.dp))
                    .border(1.dp,MaterialTheme.colorScheme.primary.copy(alpha=.25f),RoundedCornerShape(9.dp)).testTag(if(juz==0) "hatim-juz-"+value else "hatim-page-"+value)
                    .clickable { if(juz==0) { juz=value; last=HatimProgress.pages(turkey,value).first; HatimProgress.setLast(context,key,last) } else {onToggle(key,value);last=value;HatimProgress.setLast(context,key,value)} },contentAlignment=Alignment.Center) {
                    PrayerFitText(label,if(done) Color.White else MaterialTheme.colorScheme.onSurface,12f,FontWeight.Bold,Modifier.fillMaxSize().padding(4.dp))
                }
            }
        }
    }
}
