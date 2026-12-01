package com.mob.mikheev

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mob.mikheev.vpn.ConnectionState
import com.mob.mikheev.vpn.VlessLinkParser
import com.mob.mikheev.vpn.VpnManager
import com.mob.mikheev.vpn.VpnStatus
import com.mob.mikheev.vpn.VpnStorage

val PurpleMain = Color(0xFF8442AA)
val DarkBg = Color(0xFF0B142A)
val DarkSurface = Color(0xFF0D1935)
val LightBg = Color(0xFFEDF1FD)
val LightSurface = Color(0xFFE0E1E2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var isDarkTheme by rememberSaveable { mutableStateOf(true) }

            FastikVpnApp(isDarkTheme = isDarkTheme) { isDarkTheme = it }
        }
    }
}

@Composable
fun FastikVpnApp(isDarkTheme: Boolean, onThemeChange: (Boolean) -> Unit) {
    val context = LocalContext.current

    val backgroundColor = if (isDarkTheme) DarkBg else LightBg
    val textColor = if (isDarkTheme) Color.White else Color.Black
    val surfaceColor = if (isDarkTheme) DarkSurface else LightSurface
    val accentColor = PurpleMain

    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var pendingLink by remember { mutableStateOf<String?>(null) }
    var pendingVpnStart by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        pendingLink?.let { link ->
            VpnManager.connect(context, link)
            pendingLink = null
        }
    }

    fun startVpn(link: String) {
        val permission = VpnManager.prepareIntent(context)
        if (permission != null) {
            pendingLink = link
            permissionLauncher.launch(permission)
        } else {
            VpnManager.connect(context, link)
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        if (pendingVpnStart) {
            pendingVpnStart = false
            val link = VpnStorage.link(context)
            if (link == null) {
                VpnStatus.error(context.getString(R.string.error_no_link))
            } else {
                startVpn(link)
            }
        }
    }

    val state = VpnStatus.state
    val isActive = state == ConnectionState.CONNECTED || state == ConnectionState.CONNECTING

    Scaffold(
        containerColor = backgroundColor,
        bottomBar = {
            BottomNavigationBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
                backgroundColor = surfaceColor,
                iconColor = accentColor,
                inactiveColor = if (isDarkTheme) Color.Gray else Color.DarkGray
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (selectedTab) {
                0 -> HomeScreen(
                    textColor = textColor,
                    surfaceColor = surfaceColor,
                    accentColor = accentColor,
                    state = state,
                    serverAddress = VpnStatus.serverAddress,
                    errorText = VpnStatus.message,
                    uplink = VpnStatus.uplinkBytes,
                    downlink = VpnStatus.downlinkBytes,
                    uplinkSpeed = VpnStatus.uplinkSpeed,
                    downlinkSpeed = VpnStatus.downlinkSpeed,
                    pingMs = VpnStatus.pingMs,
                    pinging = VpnStatus.pinging,
                    onPing = { VpnManager.checkPing() },
                    onToggleConnection = {
                        if (isActive) {
                            VpnManager.disconnect(context)
                        } else {
                            val link = VpnStorage.link(context)
                            if (link == null) {
                                VpnStatus.error(context.getString(R.string.error_no_link))
                            } else {
                                val needsNotification = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                if (needsNotification) {
                                    pendingVpnStart = true
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    startVpn(link)
                                }
                            }
                        }
                    }
                )

                1 -> LoginScreen(textColor, surfaceColor, accentColor)
                2 -> SettingsScreen(
                    isDarkTheme = isDarkTheme,
                    onThemeChange = onThemeChange,
                    textColor = textColor,
                    accentColor = accentColor
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    textColor: Color,
    surfaceColor: Color,
    accentColor: Color,
    state: ConnectionState,
    serverAddress: String?,
    errorText: String?,
    uplink: Long,
    downlink: Long,
    uplinkSpeed: Long,
    downlinkSpeed: Long,
    pingMs: Long,
    pinging: Boolean,
    onPing: () -> Unit,
    onToggleConnection: () -> Unit
) {
    val isConnected = state == ConnectionState.CONNECTED
    val isBusy = state == ConnectionState.CONNECTING

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "FastikVPN",
            color = accentColor,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.weight(1f))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(250.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.5f), Color.Transparent)
                    ),
                    shape = CircleShape
                )
                .clickable { onToggleConnection() }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(180.dp)
                    .background(
                        if (isActiveForColor(state)) accentColor else Color.Gray,
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Wifi,
                    contentDescription = "Connect",
                    tint = Color.White,
                    modifier = Modifier.size(80.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = when (state) {
                ConnectionState.CONNECTED -> "Подключено"
                ConnectionState.CONNECTING -> "Подключение…"
                ConnectionState.ERROR -> "Ошибка"
                ConnectionState.DISCONNECTED -> "Отключено"
            },
            color = textColor,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        if (!errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorText,
                color = Color(0xFFFF6B6B),
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }

        if (isBusy) {
            Spacer(modifier = Modifier.height(16.dp))
            androidx.compose.material3.CircularProgressIndicator(
                color = accentColor,
                strokeWidth = 2.dp,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(surfaceColor)
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = accentColor
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(text = "Сервер:", color = textColor.copy(alpha = 0.7f), fontSize = 12.sp)
                        Text(
                            text = serverAddress ?: "не подключён",
                            color = textColor,
                            fontSize = 14.sp
                        )
                    }
                }

                if (isConnected) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatItem(
                            label = stringResource(R.string.stats_download),
                            value = formatBytes(downlink),
                            textColor = textColor
                        )
                        StatItem(
                            label = stringResource(R.string.stats_upload),
                            value = formatBytes(uplink),
                            textColor = textColor
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatItem(
                            label = stringResource(R.string.stats_speed),
                            value = "↓ ${formatSpeed(downlinkSpeed)}  ↑ ${formatSpeed(uplinkSpeed)}",
                            textColor = textColor
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.stats_ping),
                                color = textColor.copy(alpha = 0.7f),
                                fontSize = 12.sp
                            )
                            Text(
                                text = when {
                                    pinging -> stringResource(R.string.stats_checking)
                                    pingMs >= 0 -> "$pingMs мс"
                                    else -> stringResource(R.string.stats_unavailable)
                                },
                                color = textColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onPing,
                        enabled = !pinging,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(text = stringResource(R.string.stats_check), color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatItem(label: String, value: String, textColor: Color) {
    Column {
        Text(text = label, color = textColor.copy(alpha = 0.7f), fontSize = 12.sp)
        Text(text = value, color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

private fun formatBytes(value: Long): String {
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    val v = value.toDouble()
    return when {
        v >= gb -> String.format(Locale.US, "%.2f GB", v / gb)
        v >= mb -> String.format(Locale.US, "%.1f MB", v / mb)
        v >= kb -> String.format(Locale.US, "%.0f KB", v / kb)
        else -> "$value B"
    }
}

private fun formatSpeed(bytesPerSec: Long): String = "${formatBytes(bytesPerSec)}/s"

private fun isActiveForColor(state: ConnectionState): Boolean =
    state == ConnectionState.CONNECTED || state == ConnectionState.CONNECTING

@Composable
fun LoginScreen(textColor: Color, surfaceColor: Color, accentColor: Color) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "FastikVPN",
            color = accentColor,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.weight(1f))

        Text(text = "Вход", color = accentColor, fontSize = 32.sp, fontWeight = FontWeight.Bold)

        Spacer(modifier = Modifier.height(32.dp))

        CustomTextField(placeholder = "логин", surfaceColor = surfaceColor, textColor = textColor)
        Spacer(modifier = Modifier.height(16.dp))
        CustomTextField(placeholder = "password", surfaceColor = surfaceColor, textColor = textColor)

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {},
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .width(200.dp)
                .height(48.dp)
                .shadow(10.dp, spotColor = accentColor)
        ) {
            Text(text = "Войти", fontSize = 18.sp, color = Color.White)
        }

        Spacer(modifier = Modifier.weight(1.5f))
    }
}

@Composable
fun CustomTextField(placeholder: String, surfaceColor: Color, textColor: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(surfaceColor)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(text = placeholder, color = textColor.copy(alpha = 0.5f))
    }
}

@Composable
fun SettingsScreen(
    isDarkTheme: Boolean,
    onThemeChange: (Boolean) -> Unit,
    textColor: Color,
    accentColor: Color
) {
    val context = LocalContext.current
    var link by remember { mutableStateOf(VpnStorage.link(context).orEmpty()) }
    var hint by remember { mutableStateOf<String?>(null) }
    var hintIsError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "FastikVPN",
            color = accentColor,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(32.dp))

        Text(text = "Настройки", color = accentColor, fontSize = 32.sp, fontWeight = FontWeight.Bold)

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Сервер",
            color = textColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = link,
            onValueChange = {
                link = it
                hint = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Ссылка vless://") },
            textStyle = TextStyle(fontSize = 12.sp, color = textColor),
            maxLines = 4,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentColor,
                unfocusedBorderColor = textColor.copy(alpha = 0.3f),
                focusedLabelColor = accentColor,
                unfocusedLabelColor = textColor.copy(alpha = 0.6f),
                cursorColor = accentColor
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val text = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty().trim()
                if (text.isBlank()) {
                    hintIsError = true
                    hint = "Буфер обмена пуст"
                } else {
                    link = text
                    val result = VlessLinkParser.parse(text)
                    val error = result.exceptionOrNull()?.message
                    if (error == null) {
                        VpnStorage.saveLink(context, text)
                        VpnStatus.clearError()
                        hintIsError = false
                        hint = "Импортировано и сохранено"
                    } else {
                        hintIsError = true
                        hint = error
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = accentColor.copy(alpha = 0.85f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Вставить из буфера", fontSize = 16.sp, color = Color.White)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                val result = VlessLinkParser.parse(link)
                val error = result.exceptionOrNull()?.message
                if (error == null) {
                    VpnStorage.saveLink(context, link)
                    VpnStatus.clearError()
                    hintIsError = false
                    hint = "Сохранено"
                } else {
                    hintIsError = true
                    hint = error
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Сохранить", fontSize = 16.sp, color = Color.White)
        }

        if (hint != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = hint.orEmpty(),
                color = if (hintIsError) Color(0xFFFF6B6B) else textColor.copy(alpha = 0.7f),
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.Start)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "Тема",
            color = textColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.Start)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ThemeButton(
                text = "Темная",
                isSelected = isDarkTheme,
                onClick = { onThemeChange(true) },
                accentColor = accentColor
            )
            ThemeButton(
                text = "Светлая",
                isSelected = !isDarkTheme,
                onClick = { onThemeChange(false) },
                accentColor = accentColor
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun ThemeButton(text: String, isSelected: Boolean, onClick: () -> Unit, accentColor: Color) {
    val background = if (isSelected) accentColor else Color.Gray.copy(alpha = 0.3f)
    val contentColor = Color.White

    Box(
        modifier = Modifier
            .width(120.dp)
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .clickable { onClick() }
            .then(
                if (isSelected) Modifier.shadow(15.dp, spotColor = accentColor) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = contentColor, fontSize = 16.sp)
    }
}

@Composable
fun BottomNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    backgroundColor: Color,
    iconColor: Color,
    inactiveColor: Color
) {
    NavigationBar(
        containerColor = backgroundColor,
        tonalElevation = 8.dp
    ) {
        val items = listOf(
            Icons.Default.Home,
            Icons.Default.Person,
            Icons.Default.Settings
        )

        items.forEachIndexed { index, icon ->
            NavigationBarItem(
                selected = selectedTab == index,
                onClick = { onTabSelected(index) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selectedTab == index) iconColor else inactiveColor
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = Color.Transparent
                )
            )
        }
    }
}
