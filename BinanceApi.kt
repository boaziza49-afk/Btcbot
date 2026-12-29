package com.example.btcbot

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.FormBody
import org.json.JSONArray
import org.json.JSONObject
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class BinanceApi(
    private val apiKey: String,
    private val secret: String,
    private val baseUrl: String = "https://testnet.binance.vision"
) {
    private val client = OkHttpClient()

    private fun sign(query: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(), "HmacSHA256"))
        return mac.doFinal(query.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    fun closes(symbol: String, interval: String, limit: Int): List<Double> {
        val url = "$baseUrl/api/v3/klines?symbol=$symbol&interval=$interval&limit=$limit"
        val body = client.newCall(Request.Builder().url(url).build()).execute().use { it.body!!.string() }
        val arr = JSONArray(body)
        return (0 until arr.length()).map { arr.getJSONArray(it).getString(4).toDouble() }
    }

    fun balance(asset: String): Double {
        val q = "timestamp=${System.currentTimeMillis()}"
        val url = "$baseUrl/api/v3/account?$q&signature=${sign(q)}"
        val req = Request.Builder().url(url).header("X-MBX-APIKEY", apiKey).build()
        val body = client.newCall(req).execute().use { it.body!!.string() }
        val balances = JSONObject(body).getJSONArray("balances")
        for (i in 0 until balances.length()) {
            val b = balances.getJSONObject(i)
            if (b.getString("asset") == asset) return b.getString("free").toDouble()
        }
        return 0.0
    }

    fun marketOrder(symbol: String, side: String, amount: String): String {
        val param = if (side == "BUY") "quoteOrderQty" else "quantity"
        val q = "symbol=$symbol&side=$side&type=MARKET&$param=$amount&timestamp=${System.currentTimeMillis()}"
        val form = FormBody.Builder().build()
        val req = Request.Builder()
            .url("$baseUrl/api/v3/order?$q&signature=${sign(q)}")
            .header("X-MBX-APIKEY", apiKey)
            .post(form)
            .build()
        return client.newCall(req).execute().use { it.body!!.string() }
    }
}
