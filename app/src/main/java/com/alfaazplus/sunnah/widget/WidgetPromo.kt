package com.alfaazplus.sunnah.widget

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.components.common.AppBar
import com.alfaazplus.sunnah.ui.components.dialogs.BottomSheet
import com.alfaazplus.sunnah.ui.theme.Lusitana
import com.alfaazplus.sunnah.ui.theme.LocalMarkazColors
import com.alfaazplus.sunnah.ui.theme.MarkazPalette
import com.alfaazplus.sunnah.ui.theme.MarkazRadius
import com.alfaazplus.sunnah.ui.theme.MarkazShapes
import com.alfaazplus.sunnah.ui.theme.MarkazSpacing
import com.alfaazplus.sunnah.ui.theme.MarkazTheme

@Composable
fun WidgetPreviewCard(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .background(
                brush = Brush.linearGradient(
                    listOf(
                        Color(0xFF072857),
                        Color(0xFF041E42),
                        Color(0xFF021229),
                    )
                ),
                shape = RoundedCornerShape(MarkazRadius.lg),
            )
            .border(
                width = 1.dp,
                color = Color(0x2EDABC7E),
                shape = RoundedCornerShape(MarkazRadius.lg),
            )
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .background(
                        color = Color(0x24DABC7E),
                        shape = RoundedCornerShape(MarkazRadius.sm),
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Image(
                    painter = androidx.compose.ui.res.painterResource(R.drawable.ic_stat_markazsunnah),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(MarkazPalette.GoldBrand),
                    modifier = Modifier.size(14.dp),
                )
                androidx.compose.foundation.layout.Spacer(Modifier.size(4.dp))
                Text(
                    text = stringResource(R.string.hadith_of_the_day),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                    ),
                    color = MarkazPalette.GoldBrand,
                )
            }
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        color = Color(0x1AFFFFFF),
                        shape = RoundedCornerShape(MarkazRadius.sm),
                    ),
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) {
                Image(
                    painter = androidx.compose.ui.res.painterResource(R.drawable.widget_ic_share),
                    contentDescription = stringResource(R.string.widget_share),
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        Text(
            text = stringResource(R.string.widget_preview_excerpt),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = Lusitana,
                fontSize = 15.sp,
                lineHeight = 22.sp,
            ),
            color = Color(0xFFEDF2F8),
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
        )
        androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
        androidx.compose.foundation.layout.Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .height(1.dp)
                .background(Color(0x1FEDF2F8)),
        )
        Text(
            text = stringResource(R.string.widget_source_example),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = MarkazPalette.GoldBrand,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
fun WidgetPromoSheet(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onInstall: () -> Unit,
) {
    BottomSheet(
        isOpen = isOpen,
        onDismiss = onDismiss,
        icon = R.drawable.ic_widget,
        title = stringResource(R.string.widget_promo_title),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MarkazSpacing.lg)
                .padding(bottom = MarkazSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(MarkazSpacing.md),
        ) {
            WidgetPreviewCard()
            Text(
                text = stringResource(R.string.widget_promo_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalMarkazColors.current.ink2,
            )
            Button(
                onClick = onInstall,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MarkazPalette.BrandPrimary,
                    contentColor = MarkazPalette.Canvas,
                ),
            ) {
                Text(stringResource(R.string.widget_install))
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.widget_later))
            }
        }
    }
}

class WidgetGuideActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MarkazTheme {
                WidgetGuideScreen(onClose = { finish() })
            }
        }
    }
}

@Composable
private fun WidgetGuideScreen(onClose: () -> Unit) {
    Scaffold(
        topBar = { AppBar(title = stringResource(R.string.widget_guide_title)) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(MarkazSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(MarkazSpacing.lg),
        ) {
            WidgetPreviewCard()
            Text(
                text = stringResource(R.string.widget_guide_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalMarkazColors.current.ink2,
            )
            Button(
                onClick = onClose,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MarkazPalette.BrandPrimary,
                    contentColor = MarkazPalette.Canvas,
                ),
            ) {
                Text(stringResource(R.string.widget_guide_ok))
            }
        }
    }
}

fun pinWidgetOrGuide(context: android.content.Context) {
    if (!WidgetPinHelper.requestPin(context)) {
        context.startActivity(
            Intent(context, WidgetGuideActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } else {
        Toast.makeText(context, R.string.widget_pin_success, Toast.LENGTH_SHORT).show()
    }
}
