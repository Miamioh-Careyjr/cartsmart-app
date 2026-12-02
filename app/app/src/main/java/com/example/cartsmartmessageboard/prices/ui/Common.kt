package com.example.cartsmartmessageboard.prices.ui

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.cartsmartmessageboard.prices.data.KROGER_ID
import com.example.cartsmartmessageboard.prices.data.Listing
import com.example.cartsmartmessageboard.prices.data.WALMART_ID
import java.util.Date
import java.util.Locale

fun money(v: Double?): String = if (v == null) "-" else String.format(Locale.US, "$%.2f", v)

fun ago(d: Date?): String? = d?.let {
    DateUtils.getRelativeTimeSpanString(it.time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()
}

/** Key in products/{id}.checkedAt for a store: kroger, walmart, or google for the rest. */
fun sourceKey(storeId: String) = when (storeId) {
    KROGER_ID -> "kroger"
    WALMART_ID -> "walmart"
    else -> "google"
}

/** Kroger first, then Walmart, then the Google Shopping stores. */
fun storeRank(storeId: String) = when (storeId) {
    KROGER_ID -> 0
    WALMART_ID -> 1
    else -> 2
}

@Composable
fun ProductImage(url: String?, size: Dp, modifier: Modifier = Modifier) {
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White),
    )
}

@Composable
fun PriceLine(l: Listing) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(money(l.price), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        val regular = l.regularPrice
        if (l.onSale && regular != null && l.price != null && regular > l.price) {
            Text(
                money(regular),
                style = MaterialTheme.typography.bodySmall,
                textDecoration = TextDecoration.LineThrough,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        l.unitPriceText?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
