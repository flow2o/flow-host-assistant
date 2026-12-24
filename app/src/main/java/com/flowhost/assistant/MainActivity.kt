package com.flowhost.assistant

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.app.AppOpsManager
import android.os.Process
import android.graphics.BitmapFactory
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.flowhost.assistant.capture.ProjectionService
import com.flowhost.assistant.data.ScreenshotStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { AssistantScreen(this) } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssistantScreen(context: Context) {
    val store = remember { ScreenshotStore(context) }
    var running by remember { mutableStateOf(ProjectionService.isRunning(context)) }
    var images by remember { mutableStateOf(store.list()) }
    var status by remember { mutableStateOf("Monitoringni boshlashga tayyor") }
    var selectedImage by remember { mutableStateOf<java.io.File?>(null) }
    var usageAccess by remember { mutableStateOf(hasUsageAccess(context)) }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            val service = Intent(context, ProjectionService::class.java).apply {
                action = ProjectionService.ACTION_START
                putExtra(ProjectionService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ProjectionService.EXTRA_DATA, data)
            }
            ContextCompat.startForegroundService(context, service)
            running = true
            status = "Ekran kuzatuvi faol. PUBG'ga o'tishingiz mumkin."
        } else status = "Ekran olish ruxsati berilmadi."
    }

    LaunchedEffect(Unit) {
        while (true) { val now = ProjectionService.isRunning(context); if (running && !now) status = "Monitoring to'xtagan."; running = now; images = withContext(Dispatchers.IO) { store.list() }; usageAccess = hasUsageAccess(context); delay(2000) }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF3B82F6), background = Color(0xFF0B1220), surface = Color(0xFF172235))) {
        Scaffold(topBar = { TopAppBar(title = { Column { Text("FLOW HOST"); Text("ASSISTANT • V1.2", style = MaterialTheme.typography.labelSmall) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF101B2C), titleContentColor = Color.White)) }, containerColor = Color(0xFF0B1220)) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF172235))) {
                        Column(Modifier.fillMaxWidth().padding(18.dp)) {
                            Text("MONITORING STATUS", color = Color.LightGray)
                            Text(if (running) "ACTIVE" else "READY", color = if (running) Color(0xFF4ADE80) else Color.White, style = MaterialTheme.typography.headlineMedium)
                            Text(status, color = Color(0xFFCBD5E1))
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF172235))) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("PUBG GL / KR aniqlash", color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text(if (usageAccess) "Usage Access: ruxsat berilgan" else "Usage Access: ruxsat kerak", color = if (usageAccess) Color(0xFF4ADE80) else Color(0xFFFBBF24))
                            Text("Screenshot faqat PUBG Global (com.tencent.ig) yoki PUBG KR (com.pubg.krmobile) oldingi planda bo'lganda saqlanadi.", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }, modifier = Modifier.fillMaxWidth()) { Text("Usage Access sozlamalari") }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { if (!hasUsageAccess(context)) { status = "Avval Usage Access ruxsatini bering."; context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) } else if (!Settings.canDrawOverlays(context)) { status = "Avval 'ustida ko'rsatish' ruxsatini bering, keyin qayta Boshlash bosing."; context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:${context.packageName}"))) } else { val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager; permission.launch(mgr.createScreenCaptureIntent()) } }, enabled = !running, modifier = Modifier.weight(1f)) { Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Boshlash") }
                        OutlinedButton(onClick = { context.startService(Intent(context, ProjectionService::class.java).setAction(ProjectionService.ACTION_STOP)); running = false; status = "Monitoring to'xtatildi." }, enabled = running, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Stop, null); Spacer(Modifier.width(6.dp)); Text("To'xtatish") }
                    }
                }
                item { Text("PUBG ustidagi 📸 tugmasini bosing (uni surish mumkin). Android 14+ da ruxsat oynasida 'Bitta ilova' va PUBG'ni tanlang: bildirishnomalar rasmga tushmaydi.", color = Color(0xFFFBBF24), style = MaterialTheme.typography.bodySmall) }
                item { Text("SCREENSHOTLAR (${images.size})", color = Color.White, style = MaterialTheme.typography.titleMedium) }
                if (images.isEmpty()) item { Text("Hozircha screenshot yo'q. Monitoringni yoqing va PUBG ustidagi 📸 tugmasini bosing.", color = Color(0xFF94A3B8)) }
                items(images, key = { it.absolutePath }) { file ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF172235))) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clickable { selectedImage = file }) { Text(file.name, color = Color.White); Text("${file.length() / 1024} KB • Ko'rish uchun bosing", color = Color.LightGray, style = MaterialTheme.typography.labelSmall) }
                            IconButton(onClick = { store.delete(file); images = store.list() }) { Icon(Icons.Default.Delete, contentDescription = "O'chirish", tint = Color(0xFFF87171)) }
                        }
                    }
                }
                item { Text("Eslatma: Android ekran olish va Usage Access ruxsatlari talab qilinadi. PUBG faol bo'lmaganida screenshot saqlanmaydi. Hozircha match natijasi avtomatik aniqlanmaydi.", color = Color(0xFFFBBF24), style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
    selectedImage?.let { file ->
        val bitmap = remember(file.absolutePath) { BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = 2 }) }
        AlertDialog(
            onDismissRequest = { selectedImage = null },
            confirmButton = { TextButton(onClick = { selectedImage = null }) { Text("Yopish") } },
            title = { Text(file.name) },
            text = { if (bitmap != null) Image(bitmap.asImageBitmap(), contentDescription = "Screenshot", modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.Fit) else Text("Rasmni ochib bo'lmadi") }
        )
    }
}

private fun hasUsageAccess(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    @Suppress("DEPRECATION")
    return appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED
}
