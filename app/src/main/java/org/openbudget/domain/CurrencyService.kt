package org.openbudget.domain

import java.net.HttpURLConnection
import java.net.URL
import java.math.BigDecimal
import org.json.JSONObject

object CurrencyService {
    fun fetchRate(from: String, to: String): BigDecimal? {
        require(from.matches(Regex("[A-Z]{3}")) && to.matches(Regex("[A-Z]{3}")))
        if (from == to) return BigDecimal.ONE
        val url = URL("https://api.frankfurter.app/latest?from=$from&to=$to")
        val connection = url.openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            if (connection.responseCode != 200) null
            else {
                val text = connection.inputStream.bufferedReader().use { it.readText() }
                val value = JSONObject(text).optJSONObject("rates")?.optString(to)?.takeIf(String::isNotBlank)
                value?.let(::BigDecimal)
            }
        } finally {
            connection.disconnect()
        }
    }
}
