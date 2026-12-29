package com.example.btcbot

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*

class BotService : Service() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var job: Job? = null

    private val symbol = "BTCUSDT"
    private val interval = "15m"
    private val buyUsdt = "50"
    private val stopLossPct = 0.01
    private val takeProfitPct = 0.02

    private var lastCandleCount = 0

    private val prefs by lazy { getSharedPreferences("btcbot_state", Context.MODE_PRIVATE) }
    private var entryPrice: Double
        get() = prefs.getFloat("entry", 0f).toDouble()
        set(v) { prefs.edit().putFloat("entry", v.toFloat()).apply() }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val apiKey = intent?.getStringExtra("key") ?: Session.key ?: return START_NOT_STICKY
        val secret = intent?.getStringExtra("secret") ?: Session.secret ?: return START_NOT_STICKY
        Session.key = apiKey
        Session.secret = secret

        startForeground(1, buildNotification("Bot running on Testnet"))
        val api = BinanceApi(apiKey, secret)

        job?.cancel()
        job = scope.launch {
            while (isActive) {
                try { tick(api) } catch (e: Exception) { e.printStackTrace() }
                delay(60_000)
            }
        }
        return START_STICKY
    }

    private fun tick(api: BinanceApi) {
        val closes = api.closes(symbol, interval, 300)
        val price = closes.last()

        val entry = entryPrice
        if (entry > 0) {
            val change = (price - entry) / entry
            if (change <= -stopLossPct || change >= takeProfitPct) {
                sellAll(api)
                return
            }
        }

        lastCandleCount++
        if (lastCandleCount % 15 != 1) return

        when (Strategy.evaluate(closes)) {
            Signal.BUY -> if (entryPrice == 0.0) {
                api.marketOrder(symbol, "BUY", buyUsdt)
                entryPrice = price
                updateNotification("Bought at $price")
            }
            Signal.SELL -> if (entryPrice > 0) sellAll(api)
            Signal.NONE -> {}
        }
    }

    private fun sellAll(api: BinanceApi) {
        val btc = api.balance("BTC")
        val qty = (Math.floor(btc * 100000) / 100000).toString()
        if (btc > 0.00001) {
            api.marketOrder(symbol, "SELL", qty)
            updateNotification("Sold, trade closed")
        }
        entryPrice = 0.0
    }

    private fun buildNotification(text: String): Notification {
        val channelId = "btcbot"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(channelId, "BTC Bot", NotificationManager.IMPORTANCE_LOW)
        )
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("BTC Bot")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(text: String) {
        getSystemService(NotificationManager::class.java).notify(1, buildNotification(text))
    }

    override fun onDestroy() { job?.cancel(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}

object Session {
    var key: String? = null
    var secret: String? = null
}
