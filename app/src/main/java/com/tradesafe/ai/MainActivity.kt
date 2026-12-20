package com.tradesafe.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tradesafe.ai.analysis.TechnicalAnalysis
import com.tradesafe.ai.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Bg=Color(0xFF090B10); private val Panel=Color(0xFF11151D); private val Muted=Color(0xFF8992A3); private val Green=Color(0xFF35D07F); private val Red=Color(0xFFFF5C6C); private val Accent=Color(0xFF7C6CFF)

class MainActivity: ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { App() } }
}

@Composable fun App(){
    var market by remember { mutableStateOf(DemoMarket.market("BTCUSDT")) }
    var selected by remember { mutableStateOf("BTCUSDT") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun refresh(symbol: String = selected) { scope.launch { loading = true; error = null; try { market = BybitRepository.load(symbol) } catch (e: Exception) { error = e.message ?: "Не удалось получить данные Bybit" } finally { loading = false } } }
    var tab by remember { mutableIntStateOf(0) }
    var analyzing by remember { mutableStateOf(true) }
    LaunchedEffect(selected) { refresh(selected) }
    LaunchedEffect(analyzing, selected) { while (analyzing) { delay(15_000); refresh(selected) } }
    val result=remember(market){ TechnicalAnalysis.analyze(market) }
    MaterialTheme(colorScheme=darkColorScheme(background=Bg, surface=Panel, primary=Accent)){
        Scaffold(containerColor=Bg, bottomBar={NavigationBar(containerColor=Color(0xFF0C0F15)){ listOf("Главная","Рынок","Сигналы","Портфель").forEachIndexed{ i,t-> NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Text(listOf("⌂","◉","⚡","▣")[i])},label={Text(t, fontSize=10.sp)}) } }}) { pad ->
            LazyColumn(modifier=Modifier.padding(pad).padding(horizontal=16.dp), verticalArrangement=Arrangement.spacedBy(12.dp), contentPadding=PaddingValues(vertical=16.dp)){
                item{ Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically){ Column{ Text("TRADE SAFE PRO", fontWeight=FontWeight.Bold, fontSize=20.sp); Text("Bybit • Spot • 15m • технический анализ", color=Muted, fontSize=12.sp) }; Row(verticalAlignment=Alignment.CenterVertically){ Box(Modifier.size(8.dp).background(Green, RoundedCornerShape(50))); Spacer(Modifier.width(6.dp)); Text(if(loading)"SYNC" else if(analyzing)"LIVE" else "PAUSE", color=Green, fontSize=12.sp) } } }
                item{ error?.let { msg -> Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF3A2026)), shape=RoundedCornerShape(12.dp)) { Text("Нет свежих данных Bybit: $msg", modifier=Modifier.padding(12.dp), color=Color(0xFFFFB8BE), fontSize=12.sp) } } }
                item{ Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){ listOf("BTCUSDT","ETHUSDT","BNBUSDT","SOLUSDT","XRPUSDT").forEach{ s-> FilterChip(selected=selected==s,onClick={selected=s},label={Text(s.removeSuffix("USDT"))}) } } }
                item{ Card(shape=RoundedCornerShape(20.dp), colors=CardDefaults.cardColors(containerColor=Panel)){ Column(Modifier.padding(16.dp)){ Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){ Column{Text(selected, fontWeight=FontWeight.Bold,fontSize=22.sp);Text("Bybit Spot • 15 минут",color=Muted,fontSize=12.sp)}; Column(horizontalAlignment=Alignment.End){Text("$ ${"%.4f".format(market.price)}",fontWeight=FontWeight.Bold,fontSize=22.sp);Text("${if(market.changePct>=0)"+" else ""}${"%.2f".format(market.changePct)}%",color=if(market.changePct>=0)Green else Red)}}; Spacer(Modifier.height(12.dp)); PriceChart(market.candles); Spacer(Modifier.height(10.dp)); Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("1Д",color=Accent); Text("5Д",color=Muted); Text("1М",color=Muted); Text("6М",color=Muted); Text("1Г",color=Muted)} } } }
                item{ val sc=when(result.signal){Signal.BUY->Green;Signal.SELL->Red;Signal.WAIT->Color(0xFFFFC857)}; Card(shape=RoundedCornerShape(20.dp),colors=CardDefaults.cardColors(containerColor=Panel)){ Column(Modifier.padding(16.dp)){ Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){ Column{Text("СИГНАЛ",color=Muted,fontSize=11.sp);Text(result.signal.name,fontWeight=FontWeight.Black,fontSize=30.sp,color=sc)}; Column(horizontalAlignment=Alignment.End){Text("Уверенность",color=Muted,fontSize=11.sp);Text("${result.confidence}%",fontSize=22.sp,fontWeight=FontWeight.Bold)} }; Spacer(Modifier.height(12.dp)); Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){ Metric("Вход","${"%.2f".format(result.entryLow)}–${"%.2f".format(result.entryHigh)}");Metric("Стоп","${"%.2f".format(result.stop)}");Metric("TP1","${"%.2f".format(result.tp1)}");Metric("TP2","${"%.2f".format(result.tp2)}")}; Spacer(Modifier.height(14.dp)); Text("Почему",fontWeight=FontWeight.Bold); result.reasons.forEach{Text("• $it",color=Muted,fontSize=13.sp,modifier=Modifier.padding(top=4.dp))}; Spacer(Modifier.height(14.dp)); Button(onClick={ refresh() },modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp)){Text("ОБНОВИТЬ ДАННЫЕ BYBIT")}; Spacer(Modifier.height(6.dp)); Text("Публичные котировки Bybit. Сигнал — расчёт индикаторов, не гарантия результата. Сделки приложение не открывает.",color=Muted,fontSize=10.sp) } } }
                item{ Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){ InfoCard("RSI","14", "Импульс"); InfoCard("EMA","9 / 21","Тренд"); InfoCard("Таймфрейм","15m","Свечи") } }
                item{ Text("Последние сигналы",fontSize=18.sp,fontWeight=FontWeight.Bold); listOf("${selected.removeSuffix("USDT")} • ${result.signal} • ${result.confidence}%", "Источник: Bybit V5 Spot API", "Обновление примерно каждые 15 секунд").forEach{ Row(Modifier.fillMaxWidth().padding(vertical=8.dp),horizontalArrangement=Arrangement.SpaceBetween){Text(it, color=Color.LightGray);Text("›",color=Muted)} } }
            }
        }
    }
}
@Composable fun Metric(a:String,b:String){Column{Text(a,color=Muted,fontSize=10.sp);Text(b,fontWeight=FontWeight.SemiBold,fontSize=13.sp)}}
@Composable fun InfoCard(a:String,b:String,c:String){Card(modifier=Modifier.width(104.dp),colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(14.dp)){Column(Modifier.padding(12.dp)){Text(a,color=Muted,fontSize=10.sp);Text(b,fontWeight=FontWeight.Bold);Text(c,color=Muted,fontSize=10.sp)}}}
@Composable fun PriceChart(candles:List<Candle>){ Canvas(Modifier.fillMaxWidth().height(190.dp)){ val min=candles.minOf{it.low};val max=candles.maxOf{it.high};val range=(max-min).takeIf{it>0.0} ?: 1.0;val path=Path(); candles.forEachIndexed{i,c-> val x=(i*(size.width/(candles.size-1))).toFloat();val y=(size.height-((c.close-min)/range*size.height)).toFloat();if(i==0)path.moveTo(x,y)else path.lineTo(x,y)}; drawPath(path,Color(0xFF8D7CFF),style=Stroke(3f)); for(i in 0..4){val y=i*size.height/4;drawLine(Color(0xFF1D2330),Offset(0f,y),Offset(size.width,y),1f)} } }
