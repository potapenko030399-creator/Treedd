package com.tradesafe.ai.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object BybitRepository {
    private const val BASE = "https://api.bybit.com"
    suspend fun load(symbol: String, interval: String = "15"): Market = withContext(Dispatchers.IO) {
        val safeSymbol=symbol.uppercase()
        require(safeSymbol.matches(Regex("[A-Z0-9]{3,20}USDT"))) { "Поддерживаются пары вида BTCUSDT" }
        val tickerRoot=getJson("$BASE/v5/market/tickers?category=spot&symbol=$safeSymbol")
        check(tickerRoot.optInt("retCode",-1)==0) { "Bybit API: ${tickerRoot.optString("retMsg","ошибка запроса")}" }
        val ticker=tickerRoot.getJSONObject("result").getJSONArray("list").getJSONObject(0)
        val klineRoot=getJson("$BASE/v5/market/kline?category=spot&symbol=$safeSymbol&interval=$interval&limit=100")
        check(klineRoot.optInt("retCode",-1)==0) { "Bybit API: ${klineRoot.optString("retMsg","ошибка свечей")}" }
        val rows=klineRoot.getJSONObject("result").getJSONArray("list")
        val candles=buildList {
            for(i in rows.length()-1 downTo 0) {
                val row:JSONArray=rows.getJSONArray(i)
                add(Candle(row.getString(1).toDouble(),row.getString(2).toDouble(),row.getString(3).toDouble(),row.getString(4).toDouble(),row.getString(5).toDouble()))
            }
        }
        require(candles.size>=30) { "Bybit вернула недостаточно свечей" }
        Market(safeSymbol,safeSymbol.removeSuffix("USDT")+" / Tether",ticker.getString("lastPrice").toDouble(),ticker.optString("price24hPcnt","0").toDouble()*100.0,candles)
    }
    private fun getJson(url:String):JSONObject {
        val connection=URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout=10_000; connection.readTimeout=10_000; connection.requestMethod="GET"
        connection.setRequestProperty("User-Agent","TradeSafePro-Android/1.0")
        return try {
            val code=connection.responseCode; val stream=if(code in 200..299)connection.inputStream else connection.errorStream
            val body=stream.bufferedReader().use{it.readText()}
            check(code in 200..299) { "Bybit HTTP ($code): $body" }
            JSONObject(body)
        } finally { connection.disconnect() }
    }
}
