package com.example.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R
import com.example.data.repository.MarketRepository
import com.example.domain.model.TokenMarketSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class VoiceTraderGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = MarketRepository()
        val solPrice = withContext(Dispatchers.IO) {
            runCatching { repo.fetchSimpleSolPriceUsd() }.getOrDefault(0.0)
        }
        val trending = withContext(Dispatchers.IO) {
            runCatching { repo.fetchTrendingSolanaPools().take(3) }.getOrDefault(emptyList())
        }

        provideContent {
            WidgetContent(context = context, solPrice = solPrice, trending = trending)
        }
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        solPrice: Double,
        trending: List<TokenMarketSnapshot>
    ) {
        val voiceIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("voicetrader://trade?autoListen=true"),
            context,
            MainActivity::class.java
        )

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(Color(0xFF070A0F))
                .cornerRadius(20.dp)
                .padding(14.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_3d_coingecko_pulse),
                    contentDescription = "CoinGecko",
                    modifier = GlanceModifier.size(22.dp)
                )
                Spacer(GlanceModifier.width(8.dp))
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "Ticko • SOL",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFF5F8FF)),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = if (solPrice > 0.0) "SOL $${String.format("%.2f", solPrice)}" else "CoinGecko Live",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF14F195)),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
                Row(
                    modifier = GlanceModifier
                        .background(Color(0xFF14F195))
                        .cornerRadius(16.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .clickable(actionStartActivity(voiceIntent)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_3d_mic_orb),
                        contentDescription = "Start voice capture",
                        modifier = GlanceModifier.size(16.dp)
                    )
                    Spacer(GlanceModifier.width(4.dp))
                    Text(
                        text = "Speak",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF000000)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(GlanceModifier.height(10.dp))

            if (trending.isEmpty()) {
                Text(
                    text = "Tap Speak to query trending Solana pools",
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF9AA7BD)),
                        fontSize = 11.sp
                    )
                )
            } else {
                trending.forEach { pool ->
                    val changeColor = if (pool.priceChange24h >= 0) Color(0xFF14F195) else Color(0xFFFF4D6D)
                    val formattedPrice = if (pool.priceUsd < 0.01) {
                        String.format("%.6f", pool.priceUsd)
                    } else {
                        String.format("%.2f", pool.priceUsd)
                    }
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = pool.symbol,
                            style = TextStyle(
                                color = ColorProvider(Color(0xFFF5F8FF)),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = GlanceModifier.defaultWeight()
                        )
                        Text(
                            text = "$$formattedPrice",
                            style = TextStyle(
                                color = ColorProvider(Color(0xFF9AA7BD)),
                                fontSize = 11.sp
                            )
                        )
                        Spacer(GlanceModifier.width(8.dp))
                        Text(
                            text = String.format("%+.1f%%", pool.priceChange24h),
                            style = TextStyle(
                                color = ColorProvider(changeColor),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
            Spacer(GlanceModifier.height(6.dp))
            Text(
                text = "Data by CoinGecko",
                style = TextStyle(
                    color = ColorProvider(Color(0xFF65B72A)),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}

class VoiceTraderGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VoiceTraderGlanceWidget()
}
