package com.mami.gamestream

import android.content.Intent
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Bundle
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private val Bg = Color(0xFF080A0F)
private val Panel = Color(0xFF141A25)
private val Neon = Color(0xFFA8FF35)
private val Purple = Color(0xFF9B5CFF)
private val Muted = Color(0xFF9AA4B2)

data class ControlItem(val id:String,val label:String,val x:Float,val y:Float,val size:Float=54f,val alpha:Float=.8f)
data class ControlProfile(val name:String,val controls:List<ControlItem>)

object ControlJson {
    fun encode(p:ControlProfile):String {
        val a=JSONArray()
        p.controls.forEach { a.put(JSONObject().put("id",it.id).put("label",it.label).put("x",it.x).put("y",it.y).put("size",it.size).put("alpha",it.alpha)) }
        return JSONObject().put("name",p.name).put("controls",a).toString(2)
    }
    fun decode(raw:String):ControlProfile {
        val root=JSONObject(raw); val a=root.getJSONArray("controls")
        val list=(0 until a.length()).map { i -> val o=a.getJSONObject(i); ControlItem(o.getString("id"),o.getString("label"),o.getDouble("x").toFloat(),o.getDouble("y").toFloat(),o.optDouble("size",54.0).toFloat(),o.optDouble("alpha",.8).toFloat()) }
        return ControlProfile(root.optString("name","Profil"),list)
    }
    fun defaults()=ControlProfile("Minecraft Java",listOf(
        ControlItem("move","WASD",.08f,.68f,110f),ControlItem("jump","SPACE",.78f,.72f),
        ControlItem("sneak","SHIFT",.68f,.86f),ControlItem("sprint","CTRL",.88f,.86f),
        ControlItem("inventory","E",.91f,.18f),ControlItem("drop","Q",.81f,.18f),
        ControlItem("swap","F",.71f,.18f),ControlItem("left","LMB",.68f,.52f),
        ControlItem("right","RMB",.86f,.52f)
    )+(1..9).mapIndexed { i,n -> ControlItem("slot$n","$n",.08f+i*.095f,.94f,38f) })
}

class MainActivity:ComponentActivity() {
    private val imagePicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val i = Intent(this, OverlayService::class.java).setAction(OverlayService.ADD_IMAGE).setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            startService(i)
        }
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.action == OverlayService.PICK_IMAGE) imagePicker.launch("image/*")
        setContent { MamiApp() }
    }
    override fun onNewIntent(intent:Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == OverlayService.PICK_IMAGE) imagePicker.launch("image/*")
    }
}

@Composable
private fun MamiApp() {
    val context=LocalContext.current
    val prefs=remember { context.getSharedPreferences("mami_profiles",0) }
    var profile by remember { mutableStateOf(runCatching { prefs.getString("active",null)?.let(ControlJson::decode) ?: ControlJson.defaults() }.getOrElse { ControlJson.defaults() }) }
    var selected by remember { mutableStateOf(profile.controls.first().id) }
    var page by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("Sürüm 0.6 · Launcher seçimi hazır") }
    var appPickerOpen by remember { mutableStateOf(false) }
    var selectedAppPackage by remember { mutableStateOf(prefs.getString("launcher_package", null)) }
    var selectedAppLabel by remember { mutableStateOf(prefs.getString("launcher_label", null)) }
    var installedApps by remember { mutableStateOf(emptyList<ResolveInfo>()) }
    val selectedItem=profile.controls.firstOrNull { it.id==selected }
    MaterialTheme(colorScheme=darkColorScheme(primary=Neon,secondary=Purple,background=Bg,surface=Panel)) {
        Surface(Modifier.fillMaxSize(),color=Bg) {
            if (appPickerOpen) {
                AlertDialog(
                    onDismissRequest = { appPickerOpen = false },
                    containerColor = Panel,
                    title = { Text("UYGULAMA SEÇ", color = Color.White, fontWeight = FontWeight.Bold) },
                    text = {
                        if (installedApps.isEmpty()) {
                            Text("Açılabilir uygulama bulunamadı.", color = Muted)
                        } else {
                            LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(installedApps, key = { it.activityInfo.packageName }) { info ->
                                    val label = info.loadLabel(context.packageManager).toString()
                                    TextButton(
                                        onClick = {
                                            selectedAppPackage = info.activityInfo.packageName
                                            selectedAppLabel = label
                                            prefs.edit().putString("launcher_package", selectedAppPackage).putString("launcher_label", selectedAppLabel).apply()
                                            appPickerOpen = false
                                            message = "$label seçildi."
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(label, color = Color.White, modifier = Modifier.weight(1f))
                                        Text("SEÇ", color = Neon)
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { appPickerOpen = false }) { Text("KAPAT", color = Neon) }
                    }
                )
            }
            Column(Modifier.fillMaxSize().padding(18.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("MAMI",color=Neon,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=4.sp)
                        Text("GAME STREAM",color=Color.White,fontSize=25.sp,fontWeight=FontWeight.Black)
                    }
                    Box(Modifier.size(44.dp).background(Purple.copy(alpha=.2f),RoundedCornerShape(14.dp)).border(1.dp,Purple,RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center) {
                        Text("M",color=Neon,fontSize=23.sp,fontWeight=FontWeight.Black)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(message,color=Muted,fontSize=12.sp)
                Spacer(Modifier.height(12.dp))
                when(page) {
                    1 -> {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            TextButton(onClick={page=0}) { Text("← GERİ",color=Neon) }
                            Text("KONTROL DÜZENİ",color=Color.White,fontWeight=FontWeight.Bold)
                        }
                        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                            items(profile.controls,key={it.id}) { c ->
                                Card(onClick={selected=c.id},colors=CardDefaults.cardColors(containerColor=if(selected==c.id) Purple.copy(alpha=.25f) else Panel)) {
                                    Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                                        Text(c.label,color=Color.White,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
                                        Text("X "+c.x+" · Y "+c.y,color=Muted,fontSize=11.sp)
                                    }
                                }
                            }
                        }
                        if(selectedItem!=null) {
                            Text("Seçili: "+selectedItem.label,color=Neon,fontWeight=FontWeight.Bold)
                            Text("X konumu",color=Muted,fontSize=11.sp)
                            Slider(selectedItem.x,{v->profile=profile.copy(controls=profile.controls.map { if(it.id==selected) it.copy(x=v) else it })},valueRange=0f..0.9f)
                            Text("Y konumu",color=Muted,fontSize=11.sp)
                            Slider(selectedItem.y,{v->profile=profile.copy(controls=profile.controls.map { if(it.id==selected) it.copy(y=v) else it })},valueRange=0f..0.95f)
                            Text("Saydamlık",color=Muted,fontSize=11.sp)
                            Slider(selectedItem.alpha,{v->profile=profile.copy(controls=profile.controls.map { if(it.id==selected) it.copy(alpha=v) else it })},valueRange=.15f..1f)
                        }
                        Button(onClick={prefs.edit().putString("active",ControlJson.encode(profile)).apply();message="Profil telefona kaydedildi."},modifier=Modifier.fillMaxWidth()) { Text("PROFİLİ KAYDET") }
                    }
                    2 -> {
                        TextButton(onClick={page=0}) { Text("← GERİ",color=Neon) }
                        Text("ANDROID İZİNLERİ",color=Color.White,fontWeight=FontWeight.Bold)
                        ActionCard("OVERLAY İZNİ","Diğer uygulamaların üzerinde gösterme iznini aç",Neon) {
                            context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+context.packageName)))
                        }
                        Text("Bu sürüm oyun girdisi enjekte etmez. Android güvenlik sınırlarını aşmaz.",color=Muted,fontSize=12.sp)
                    }
                    else -> {
                        ActionCard("KONTROL DÜZENLEYİCİ","WASD, SPACE, SHIFT, CTRL, E, Q, F, LMB, RMB ve 1–9 profili",Purple) { page=1 }
                        ActionCard("İZİNLER","Android overlay izin ayarları",Neon) { page=2 }
                        ActionCard("UYGULAMA SEÇ", selectedAppLabel ?: "Listeden MJLauncher'ı veya başka bir uygulamayı seç", Neon) {
                            val queryIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                            installedApps = context.packageManager.queryIntentActivities(queryIntent, 0)
                                .filter { it.activityInfo.packageName != context.packageName }
                                .sortedBy { it.loadLabel(context.packageManager).toString().lowercase() }
                            appPickerOpen = true
                        }
                        ActionCard("SEÇİLEN UYGULAMAYI AÇ", selectedAppLabel ?: "Önce UYGULAMA SEÇ bölümünden launcher seç", Purple) {
                            val pkg = selectedAppPackage
                            val launch = pkg?.let { context.packageManager.getLaunchIntentForPackage(it) }
                            if (launch != null) {
                                if (!Settings.canDrawOverlays(context)) {
                                    context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+context.packageName)))
                                    message = "Önce diğer uygulamaların üzerinde gösterme iznini ver."
                                } else {
                                    runCatching {
                                        val serviceIntent = Intent(context, OverlayService::class.java)
                                        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(serviceIntent) else context.startService(serviceIntent)
                                        context.startActivity(launch)
                                    }.onFailure { message = "Başlatılamadı: " + (it.localizedMessage ?: "bilinmeyen hata") }
                                }
                            } else {
                                message = "Önce UYGULAMA SEÇ bölümünden yüklü launcher'ı seç."
                            }
                        }
                        ActionCard("VARSAYILANA DÖN","Minecraft Java kontrol profili",Neon) {
                            profile=ControlJson.defaults(); selected=profile.controls.first().id; message="Varsayılan profil yüklendi."
                        }
                        Spacer(Modifier.weight(1f))
                        Text("Bu sürüm profil düzenler; gerçek klavye/fare aktarımı, oyun içi overlay ve TikTok entegrasyonu henüz yoktur.",color=Muted,fontSize=11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionCard(title:String,subtitle:String,accent:Color,action:()->Unit) {
    Card(onClick=action,modifier=Modifier.fillMaxWidth().padding(bottom=10.dp),shape=RoundedCornerShape(16.dp),colors=CardDefaults.cardColors(containerColor=Panel)) {
        Row(Modifier.padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.width(4.dp).height(40.dp).background(accent,RoundedCornerShape(4.dp)))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title,color=Color.White,fontWeight=FontWeight.Bold,fontSize=14.sp)
                Text(subtitle,color=Muted,fontSize=11.sp)
            }
            Text("›",color=accent,fontSize=24.sp)
        }
    }
}
