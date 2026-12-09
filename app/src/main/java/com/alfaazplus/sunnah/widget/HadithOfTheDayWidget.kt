package com.alfaazplus.sunnah.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.Html
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionSendBroadcast
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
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
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.db.entities.v2.HadithBlock
import com.alfaazplus.sunnah.db.entities.v2.HadithBlockType
import com.alfaazplus.sunnah.helpers.HadithHelper
import com.alfaazplus.sunnah.repository.hadith.HadithRepository
import com.alfaazplus.sunnah.ui.activities.MainActivity
import com.alfaazplus.sunnah.ui.models.HadithOfTheDay
import com.alfaazplus.sunnah.ui.utils.keys.Keys
import com.alfaazplus.sunnah.ui.utils.keys.Routes
import com.alfaazplus.sunnah.ui.utils.preferences.ReaderPreferences
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private val WidgetGold = Color(0xFFDABC7E)
private val WidgetPaper = Color(0xFFEDF2F8)
private val WidgetLine = Color(0x1FEDF2F8)

private val CompactSize = DpSize(250.dp, 80.dp)
private val MediumSize = DpSize(250.dp, 160.dp)
private val ExpandedSize = DpSize(250.dp, 240.dp)

private val OpenRouteKey = ActionParameters.Key<String>(Keys.NAV_DESTINATION)

data class HadithWidgetData(
    val arabic: String?,
    val translation: String,
    val source: String,
    val route: String?,
    val shareText: String,
)

@EntryPoint
@InstallIn(SingletonComponent::class)
interface HadithWidgetEntryPoint {
    fun hadithRepository(): HadithRepository
}

class HadithOfTheDayWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(CompactSize, MediumSize, ExpandedSize))
    override val previewSizeMode = SizeMode.Responsive(setOf(MediumSize))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = withContext(Dispatchers.IO) { loadWidgetData(context) }
        provideContent { WidgetContent(data) }
    }
}

class HadithOfTheDayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HadithOfTheDayWidget()
}

private suspend fun loadWidgetData(context: Context): HadithWidgetData {
    val fallback = HadithWidgetData(
        arabic = null,
        translation = context.getString(R.string.widget_preview_excerpt),
        source = context.getString(R.string.widget_source_example),
        route = null,
        shareText = context.getString(R.string.widget_preview_excerpt) +
            "\n\n" + context.getString(R.string.widget_source_example) +
            "\n\n" + context.getString(R.string.share_app_promo),
    )

    return runCatching {
        val repo = EntryPointAccessors
            .fromApplication(context, HadithWidgetEntryPoint::class.java)
            .hadithRepository()
        val hotd = HadithHelper.getHadithOfTheDay(repo) ?: return@runCatching fallback
        hotd.toWidgetData(context)
    }.getOrDefault(fallback)
}

private suspend fun HadithOfTheDay.toWidgetData(context: Context): HadithWidgetData {
    val lang = ReaderPreferences.getHadithTranslation()
    val translationContent = hwc.contents.firstOrNull { it.lang == lang }
        ?: hwc.contents.firstOrNull { it.lang != "ar" && it.blocks.isNotEmpty() }
    val arabicContent = hwc.contents.firstOrNull { it.lang == "ar" && it.blocks.isNotEmpty() }

    val translation = translationContent
        ?.blocks
        ?.widgetMatnText(translationContent.lang)
        ?: context.getString(R.string.widget_preview_excerpt)

    val arabic = arabicContent
        ?.blocks
        ?.widgetMatnText("ar")

    val source = "${collectionName} : ${hwc.hadith.number.orEmpty()}".trim()
    val shareText = buildString {
        append(translation)
        append("\n\n")
        append(source)
        arabic?.let { append("\n\n").append(it) }
        append("\n\n")
        append(context.getString(R.string.share_app_promo))
    }

    return HadithWidgetData(
        arabic = arabic,
        translation = translation,
        source = source,
        route = Routes.READER.args(hwc.hadith.bookId, hwc.hadithId),
        shareText = shareText,
    )
}

/** Prefer the matn only so the widget never spends space on the sanad/narrator. */
private fun List<HadithBlock>.widgetMatnText(lang: String): String? {
    val matn = filter { it.type == HadithBlockType.MATN }
        .mapNotNull { it.text }
        .joinToString(" ")
        .cleanWidgetText()
        .stripNarratorPrefix(lang)
        .takeIf { it.isNotBlank() }
    if (matn != null) return matn

    // Some collections have no explicit matn block; keep the full text minus sanad.
    return filter { it.type != HadithBlockType.SANAD }
        .mapNotNull { it.text }
        .joinToString(" ")
        .cleanWidgetText()
        .stripNarratorPrefix(lang)
        .takeIf { it.isNotBlank() }
}

/**
 * Some collections put the isnad inside the matn block. Cut at the last
 * "said/bersabda" marker so the widget starts with the actual matn. If no
 * safe marker exists, keep the full text.
 */
private fun String.stripNarratorPrefix(lang: String): String {
    val markers = if (lang.startsWith("ar")) {
        listOf("قَالَ:", "يَقُولُ:", "قَالَتْ:")
    } else {
        listOf("bersabda:", "bersabda;", "berkata:", "berkata;", "katanya:", "sabda:")
    }

    var cut = -1
    var markerLength = 0
    markers.forEach { marker ->
        val index = lastIndexOf(marker, ignoreCase = true)
        if (index > cut) {
            cut = index
            markerLength = marker.length
        }
    }
    if (cut < 0) return this

    val candidate = substring(cut + markerLength)
        .trim()
        .trim('"', '“', '”', ':', ';', ' ')
    return candidate.takeIf { it.length >= 20 } ?: this
}

private fun String.cleanWidgetText(): String {
    val parsed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        Html.fromHtml(this, Html.FROM_HTML_MODE_LEGACY)
    } else {
        Html.fromHtml(this)
    }.toString()
    return parsed.replace(Regex("\\s+"), " ").trim()
}

@Composable
private fun WidgetContent(data: HadithWidgetData) {
    val size = LocalSize.current
    val compact = size.height < 110.dp
    val expanded = size.height >= 220.dp
    val openAction = data.route?.let { route ->
        actionStartActivity<MainActivity>(
            actionParametersOf(OpenRouteKey to route),
        )
    } ?: actionStartActivity<MainActivity>()
    val context = LocalContext.current
    val shareIntent = Intent(context, WidgetShareReceiver::class.java).apply {
        action = WidgetShareReceiver.ACTION_SHARE
        putExtra(WidgetShareReceiver.EXTRA_TEXT, data.shareText)
    }
    val shareAction = actionSendBroadcast(shareIntent)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_background))
            .padding(if (compact) 12.dp else 16.dp)
            .clickable(openAction),
    ) {
        Header(data = data, compact = compact, shareAction = shareAction)

        if (compact) {
            Spacer(GlanceModifier.height(8.dp))
            Quote(
                text = data.translation,
                maxLines = 2,
                centered = false,
                fontSize = 13,
            )
            Spacer(GlanceModifier.height(4.dp))
            Source(data.source)
        } else {
            Spacer(GlanceModifier.defaultWeight())

            if (expanded && !data.arabic.isNullOrBlank()) {
                Text(
                    text = data.arabic,
                    maxLines = 5,
                    modifier = GlanceModifier.fillMaxWidth(),
                    style = TextStyle(
                        color = ColorProvider(WidgetPaper),
                        fontSize = 20.sp,
                        textAlign = TextAlign.End,
                    ),
                )
                Spacer(GlanceModifier.height(8.dp))
            }

            Quote(
                text = data.translation,
                maxLines = if (expanded) 6 else 4,
                centered = true,
                fontSize = if (expanded) 16 else 15,
            )

            Spacer(GlanceModifier.defaultWeight())
            Spacer(
                GlanceModifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ColorProvider(WidgetLine)),
            )
            Spacer(GlanceModifier.height(6.dp))
            Footer(data.source)
        }
    }
}

@Composable
private fun Header(
    data: HadithWidgetData,
    compact: Boolean,
    shareAction: androidx.glance.action.Action,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier
                .background(ImageProvider(R.drawable.widget_pill_gold))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_stat_markazsunnah),
                contentDescription = null,
                modifier = GlanceModifier.size(if (compact) 13.dp else 14.dp),
                colorFilter = ColorFilter.tint(ColorProvider(WidgetGold)),
            )
            Spacer(GlanceModifier.width(4.dp))
            Text(
                text = LocalContext.current.getString(R.string.hadith_of_the_day),
                style = TextStyle(
                    color = ColorProvider(WidgetGold),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }

        Spacer(GlanceModifier.defaultWeight())
        Box(
            modifier = GlanceModifier
                .size(34.dp)
                .background(ImageProvider(R.drawable.widget_pill_light))
                .clickable(shareAction),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.widget_ic_share),
                contentDescription = LocalContext.current.getString(R.string.widget_share),
                modifier = GlanceModifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun Quote(
    text: String,
    maxLines: Int,
    centered: Boolean,
    fontSize: Int,
) {
    Text(
        text = text,
        maxLines = maxLines,
        modifier = GlanceModifier.fillMaxWidth(),
        style = TextStyle(
            color = ColorProvider(WidgetPaper),
            fontSize = fontSize.sp,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        ),
    )
}

@Composable
private fun Source(source: String) {
    Text(
        text = source,
        maxLines = 1,
        style = TextStyle(
            color = ColorProvider(WidgetGold),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        ),
    )
}

@Composable
private fun Footer(source: String) {
    Text(
        text = source,
        maxLines = 1,
        style = TextStyle(
            color = ColorProvider(WidgetGold),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        ),
    )
}

/** Pin helper used by the menu and the one-time promo sheet. */
object WidgetPinHelper {
    fun requestPin(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, HadithOfTheDayWidgetReceiver::class.java)
        return manager.requestPinAppWidget(provider, null, null)
    }

    fun hasWidgets(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, HadithOfTheDayWidgetReceiver::class.java)
        return manager.getAppWidgetIds(provider).isNotEmpty()
    }

    fun pinOrGuide(context: Context) {
        if (!requestPin(context)) {
            context.startActivity(
                Intent(context, WidgetGuideActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}
