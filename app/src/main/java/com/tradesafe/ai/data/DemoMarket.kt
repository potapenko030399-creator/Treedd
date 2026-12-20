package com.tradesafe.ai.data

import kotlin.random.Random

object DemoMarket {
    fun market(symbol:String="BTCUSDT"):Market {
        var p=65000.0; val list=mutableListOf<Candle>()
        repeat(80) { val o=p; p+=Random.nextDouble(-180.0,210.0); val cl=p; val hi=maxOf(o,cl)+Random.nextDouble(20.0,90.0); val lo=minOf(o,cl)-Random.nextDouble(20.0,90.0); list+=Candle(o,hi,lo,cl,Random.nextDouble(1000.0,9000.0)) }
        return Market(symbol,symbol.removeSuffix("USDT")+" / Tether",p,(p-65000.0)/65000.0*100,list)
    }
}
