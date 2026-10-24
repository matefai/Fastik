package com.mob.mikheev

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val PurpleMain = Color(0xFF8442AA)
val DarkBg = Color(0xFF0B142A)
val DarkSurface = Color(0xFF0D1935)
val LightBg = Color(0xFFEDF1FD)
val LightSurface = Color(0xFFE0E1E2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var isDarkTheme by remember { mutableStateOf(true) }

            FastikVpnApp(isDarkTheme = isDarkTheme) { isDarkTheme = it }
        }
    }
}

@Composable
fun FastikVpnApp(isDarkTheme: Boolean, onThemeChange: (Boolean) -> Unit) {
    val backgroundColor = if (isDarkTheme) DarkBg else LightBg
    val textColor = if (isDarkTheme) Color.White else Color.Black
    val surfaceColor = if (isDarkTheme) DarkSurface else LightSurface
    val accentColor = PurpleMain

    var selectedTab by remember { mutableIntStateOf(0) }

    var isConnected by remember { mutableStateOf(false) }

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
                    isConnected = isConnected,
                    onToggleConnection = { isConnected = !isConnected }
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
    isConnected: Boolean,
    onToggleConnection: () -> Unit
) {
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
                        if (isConnected) accentColor else Color.Gray,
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
            text = if (isConnected) "Подключено" else "Отключено",
            color = textColor,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(surfaceColor)
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = accentColor
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(text = "Ваш IP:", color = textColor.copy(alpha = 0.7f), fontSize = 12.sp)
                    Text(
                        text = if (isConnected) "185.122.12.34" else "Скрыт",
                        color = textColor,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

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

        Text(text = "Настройки", color = accentColor, fontSize = 32.sp, fontWeight = FontWeight.Bold)

        Spacer(modifier = Modifier.height(32.dp))

        Text(text = "Тема", color = textColor, fontSize = 20.sp, fontWeight = FontWeight.Medium)

        Spacer(modifier = Modifier.height(24.dp))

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

        Spacer(modifier = Modifier.weight(1.5f))
    }
}

@Composable
fun ThemeButton(text: String, isSelected: Boolean, onClick: () -> Unit, accentColor: Color) {
    val background = if (isSelected) accentColor else Color.Gray.copy(alpha = 0.3f)
    val contentColor = if (isSelected) Color.White else Color.White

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