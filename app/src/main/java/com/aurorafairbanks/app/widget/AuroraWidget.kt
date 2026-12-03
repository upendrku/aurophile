package com.aurorafairbanks.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.aurorafairbanks.app.MainActivity
import com.aurorafairbanks.app.R
import com.aurorafairbanks.app.data.ForecastRepository
import com.aurorafairbanks.app.domain.Fairbanks
import com.aurorafairbanks.app.domain.NightForecast
import com.aurorafairbanks.app.domain.Nowcast
import com.aurorafairbanks.app.domain.ViewingModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Home-screen widget: tonight's chance, best window and a live reading when it's dark. */
class AuroraWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val bundle = withContext(Dispatchers.IO) { ForecastRepository(context).loadCached() }
        val night = bundle.tonight
        val now = bundle.nowcast
        provideContent { WidgetContent(night, now) }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            try {
                AuroraWidget().updateAll(context)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }
}

private val TextMain = Color(0xFFEAF2FF)
private val TextDim = Color(0xFF9DB0D3)

private fun accent(pct: Int): Color = when {
    pct >= 50 -> Color(0xFF3DFFA8)
    pct >= 30 -> Color(0xFF2DE2E6)
    pct >= 15 -> Color(0xFFA27BFF)
    else -> TextDim
}

@Composable
private fun WidgetContent(night: NightForecast?, now: Nowcast?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg))
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Text(
            "AURORA CHASER",
            style = TextStyle(color = ColorProvider(TextDim), fontSize = 10.sp, fontWeight = FontWeight.Medium),
        )
        Spacer(GlanceModifier.height(2.dp))
        if (night == null) {
            Text("Open the app to load", style = TextStyle(color = ColorProvider(TextMain), fontSize = 14.sp))
            return@Column
        }
        Row {
            Text(
                "${night.chance}%",
                style = TextStyle(color = ColorProvider(accent(night.chance)), fontSize = 40.sp, fontWeight = FontWeight.Bold),
            )
        }
        Text(
            "${Fairbanks.nightLabel(night.date)} · ${ViewingModel.chanceLabel(night.chance)}",
            style = TextStyle(color = ColorProvider(TextMain), fontSize = 13.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
        Spacer(GlanceModifier.height(6.dp))
        Text(
            if (night.bestStart != null) "Best ${Fairbanks.window(night.bestStart, night.bestEnd)}" else "No good window",
            style = TextStyle(color = ColorProvider(TextDim), fontSize = 12.sp),
            maxLines = 1,
        )
        Row {
            Text(
                "Kp ${ViewingModel.formatKp(night.maxKp)}",
                style = TextStyle(color = ColorProvider(TextDim), fontSize = 12.sp),
            )
            Spacer(GlanceModifier.width(8.dp))
            Text(
                "Clouds ${night.avgCloud?.let { "$it%" } ?: "–"}",
                style = TextStyle(color = ColorProvider(TextDim), fontSize = 12.sp),
            )
        }
        if (now != null && now.isDark) {
            Spacer(GlanceModifier.height(4.dp))
            Text(
                "Now ${now.chance}%",
                style = TextStyle(color = ColorProvider(accent(now.chance)), fontSize = 12.sp, fontWeight = FontWeight.Bold),
            )
        }
    }
}

class AuroraWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = AuroraWidget()
}
