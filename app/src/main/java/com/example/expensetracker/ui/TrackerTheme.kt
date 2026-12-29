package com.example.expensetracker.ui

import android.content.Context
import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private val Midnight = darkColorScheme(
    primary = Color(0xFF81DCA5), onPrimary = Color(0xFF062616),
    primaryContainer = Color(0xFF183B29), onPrimaryContainer = Color(0xFFB2F1CA),
    secondary = Color(0xFFAAB8C5), secondaryContainer = Color(0xFF232C36), onSecondaryContainer = Color(0xFFDFE7EE),
    background = Color(0xFF05070B), onBackground = Color(0xFFF0F2F4),
    surface = Color(0xFF11151B), onSurface = Color(0xFFF0F2F4),
    surfaceVariant = Color(0xFF1A2028), onSurfaceVariant = Color(0xFFA6AFBA),
    surfaceContainer = Color(0xFF11151B), surfaceContainerLow = Color(0xFF0D1117),
    surfaceContainerHigh = Color(0xFF1A2028), surfaceContainerHighest = Color(0xFF232B35),
    outline = Color(0xFF596472), outlineVariant = Color(0xFF252B32),
)
private val Ivory = lightColorScheme(
    primary = Color(0xFF064B36), onPrimary = Color.White,
    primaryContainer = Color(0xFFD9F5E5), onPrimaryContainer = Color(0xFF064B36),
    secondary = Color(0xFF52655B), secondaryContainer = Color(0xFFE8EFE9), onSecondaryContainer = Color(0xFF233C2F),
    background = Color(0xFFFAF9F5), onBackground = Color(0xFF18251F),
    surface = Color(0xFFFFFEFA), onSurface = Color(0xFF18251F),
    surfaceVariant = Color(0xFFEFF1EB), onSurfaceVariant = Color(0xFF59675F),
    surfaceContainer = Color(0xFFF1F3ED), surfaceContainerLow = Color(0xFFFAF9F5),
    surfaceContainerHigh = Color(0xFFE9EDE5), surfaceContainerHighest = Color(0xFFE1E8DF),
    outline = Color(0xFF87978C), outlineVariant = Color(0xFFDDE3D9),
)

@Composable
fun TrackerTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("appearance", Context.MODE_PRIVATE) }
    var mode by remember { mutableStateOf(prefs.getString("theme", "System") ?: "System") }
    val dark = mode == "Dark" || (mode == "System" && isSystemInDarkTheme())
    val view = LocalView.current
    SideEffect {
        val activity = context as? Activity
        if(activity != null) WindowCompat.getInsetsController(activity.window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
    CompositionLocalProvider(LocalAppearance provides Appearance(mode) {
        mode = it; prefs.edit().putString("theme", it).apply()
    }) {
        MaterialTheme(colorScheme = if(dark) Midnight else Ivory,
            shapes = Shapes(extraSmall = RoundedCornerShape(6.dp), small = RoundedCornerShape(8.dp),
                medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(16.dp), extraLarge = RoundedCornerShape(20.dp)),
            typography = Typography(
                headlineLarge = androidx.compose.ui.text.TextStyle(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.SemiBold),
                headlineMedium = androidx.compose.ui.text.TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold),
                headlineSmall = androidx.compose.ui.text.TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
                titleLarge = androidx.compose.ui.text.TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
                titleMedium = androidx.compose.ui.text.TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
                bodyLarge = androidx.compose.ui.text.TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
                bodyMedium = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
                bodySmall = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, lineHeight = 18.sp),
            ), content = content)
    }
}
private data class Appearance(val mode: String, val change: (String) -> Unit)
private val LocalAppearance = staticCompositionLocalOf { Appearance("System") {} }

@Composable fun AppearanceButton() {
    val appearance = LocalAppearance.current
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.testTag("appearance")) { LedgerIcon("Theme", "Appearance") }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            listOf("System", "Light", "Dark").forEach { mode ->
                DropdownMenuItem(text = { Text(if(mode == appearance.mode) "✓ $mode" else mode) },
                    modifier = Modifier.testTag("theme-$mode"), onClick = { appearance.change(mode); expanded = false })
            }
        }
    }
}

@Composable fun LedgerPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) { Column(content = content) }
}

/** Small vector strokes keep navigation crisp at any screen density. */
@Composable fun LedgerIcon(name: String, description: String? = null, modifier: Modifier = Modifier, color: Color = LocalContentColor.current) {
    val semantics = if(description == null) modifier else modifier.then(Modifier.semanticsLabel(description))
    Canvas(semantics.size(22.dp)) {
        fun p(x: Float, y: Float) = Offset(size.width*x, size.height*y)
        val stroke = 1.7.dp.toPx()
        fun line(x: Float,y: Float,a: Float,b: Float) = drawLine(color,p(x,y),p(a,b),stroke,StrokeCap.Round)
        when(name) {
            "Home" -> {
                val path = Path().apply { moveTo(size.width*.12f,size.height*.45f); lineTo(size.width*.5f,size.height*.12f); lineTo(size.width*.88f,size.height*.45f); moveTo(size.width*.23f,size.height*.37f); lineTo(size.width*.23f,size.height*.87f); lineTo(size.width*.77f,size.height*.87f); lineTo(size.width*.77f,size.height*.37f) }
                drawPath(path,color,style=Stroke(stroke,cap=StrokeCap.Round))
                line(.43f,.87f,.43f,.60f); line(.43f,.60f,.59f,.60f); line(.59f,.60f,.59f,.87f)
            }
            "Analytics" -> { line(.18f,.84f,.18f,.55f);line(.50f,.84f,.50f,.18f);line(.82f,.84f,.82f,.36f) }
            "Import" -> { line(.5f,.12f,.5f,.66f);line(.28f,.45f,.5f,.67f);line(.72f,.45f,.5f,.67f);line(.18f,.71f,.18f,.88f);line(.18f,.88f,.82f,.88f);line(.82f,.88f,.82f,.71f) }
            "Back" -> { line(.62f,.22f,.34f,.5f);line(.34f,.5f,.62f,.78f) }
            "Next" -> { line(.38f,.22f,.66f,.5f);line(.66f,.5f,.38f,.78f) }
            "Down" -> { line(.27f,.40f,.5f,.63f);line(.5f,.63f,.73f,.40f) }
            "Add" -> { line(.5f,.2f,.5f,.8f);line(.2f,.5f,.8f,.5f) }
            else -> { drawCircle(color,size.minDimension*.32f,style=Stroke(stroke));drawArc(color,90f,180f,true,topLeft=p(.18f,.18f),size=androidx.compose.ui.geometry.Size(size.width*.64f,size.height*.64f)) }
        }
    }
}
private fun Modifier.semanticsLabel(label: String): Modifier = this.then(Modifier.semantics { contentDescription = label })

@Composable fun PeriodTabs(selected: Period, onSelected: (Period) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.small) {
        Row(Modifier.fillMaxWidth().padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Period.entries.forEach { value ->
                val active = selected == value
                TextButton(onClick = { onSelected(value) }, shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = if(active) MaterialTheme.colorScheme.primary else Color.Transparent,
                        contentColor = if(active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant),
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp).testTag("period-${value.name}").semantics { this.selected = active }) { Text(value.name, maxLines = 1) }
            }
        }
    }
}

@Composable fun CategorySummaryCard(category: String, amount: String, modifier: Modifier = Modifier,
    progress: Float? = null, outsideSpending: Boolean = false, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer) {
                    Box(Modifier.size(32.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                        Text(category.take(1).uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Text(category, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text(amount, style = MaterialTheme.typography.bodyLarge)
                LedgerIcon("Next", modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if(outsideSpending) Text("Outside spending total", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            progress?.let { LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth().height(3.dp),
                trackColor = MaterialTheme.colorScheme.outlineVariant, gapSize = 0.dp, drawStopIndicator = {}) }
        }
    }
}
