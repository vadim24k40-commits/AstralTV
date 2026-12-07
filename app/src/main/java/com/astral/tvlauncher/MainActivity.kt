package com.astral.tvlauncher

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppItem(
    val label: String,
    val pkg: String,
    val image: Drawable,
    val isBanner: Boolean,
    val intent: Intent
)

fun loadApps(ctx: Context): List<AppItem> {
    val pm = ctx.packageManager
    val leanback = pm.queryIntentActivities(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0
    )
    val std = pm.queryIntentActivities(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
    )
    return (leanback + std)
        .filter { it.activityInfo.packageName != ctx.packageName }
        .distinctBy { it.activityInfo.packageName }
        .mapNotNull { ri ->
            val pkg = ri.activityInfo.packageName
            val intent = pm.getLeanbackLaunchIntentForPackage(pkg)
                ?: pm.getLaunchIntentForPackage(pkg) ?: return@mapNotNull null
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val banner = ri.activityInfo.loadBanner(pm)
            AppItem(
                label = ri.loadLabel(pm).toString(),
                pkg = pkg,
                image = banner ?: ri.loadIcon(pm),
                isBanner = banner != null,
                intent = intent
            )
        }
        .sortedBy { it.label.lowercase() }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Launcher() }
    }
}

@Composable
fun Launcher() {
    val ctx = LocalContext.current
    var apps by remember { mutableStateOf(emptyList<AppItem>()) }
    var focused by remember { mutableStateOf<AppItem?>(null) }

    LaunchedEffect(Unit) { apps = loadApps(ctx) }
    BackHandler { }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(Color(0xFF1B1F3B), Color(0xFF0A0B14), Color.Black)
            )
        )
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 40.dp)) {
            TopBar()
            Spacer(Modifier.height(48.dp))
            Text(
                focused?.label ?: "Приложения",
                color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.weight(1f))
            Text(
                "Приложения", color = Color(0xB3FFFFFF),
                fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                contentPadding = PaddingValues(vertical = 28.dp, horizontal = 12.dp)
            ) {
                items(apps, key = { it.pkg }) { app ->
                    AppCard(app, onFocus = { focused = app }) {
                        ctx.startActivity(app.intent)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun TopBar() {
    var time by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val f = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            time = f.format(Date())
            delay(10_000)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Text(time, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun AppCard(app: AppItem, onFocus: () -> Unit, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.18f else 1f, tween(180), label = "s")
    val shape = RoundedCornerShape(18.dp)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .width(240.dp).height(135.dp)
                .scale(scale)
                .shadow(if (focused) 24.dp else 4.dp, shape)
                .clip(shape)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF2B2F55), Color(0xFF12142A)))
                )
                .then(if (focused) Modifier.border(3.dp, Color.White, shape) else Modifier)
                .onFocusChanged {
                    focused = it.isFocused
                    if (it.isFocused) onFocus()
                }
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            val bmp = remember(app.pkg) {
                (if (app.isBanner) app.image.toBitmap(320, 180)
                else app.image.toBitmap(192, 192)).asImageBitmap()
            }
            Image(
                bitmap = bmp,
                contentDescription = app.label,
                contentScale = if (app.isBanner) ContentScale.Crop else ContentScale.Fit,
                modifier = if (app.isBanner) Modifier.fillMaxSize() else Modifier.size(80.dp)
            )
        }
        Spacer(Modifier.height(if (focused) 22.dp else 12.dp))
        Text(
            app.label,
            color = Color.White.copy(alpha = if (focused) 1f else 0.6f),
            fontSize = 18.sp,
            maxLines = 1
        )
    }
}
