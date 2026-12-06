package com.youssef.dailytasks.ui.theme

import androidx.compose.ui.graphics.Color
import com.youssef.dailytasks.data.TaskStatus

// Palette carried over from the web app Youssef already approved.
val Teal = Color(0xFF20BFA9)
val TealBright = Color(0xFF55D6C2)
val TealDeep = Color(0xFF12897B)
val TealMist = Color(0xFFD3F2EC)

val Navy = Color(0xFF0B1220)
val NavySurface = Color(0xFF172235)
val NavySurfaceHigh = Color(0xFF223248)
val NavyLine = Color(0xFF34445A)
val Ink = Color(0xFF0F1A2A)
val Slate = Color(0xFF718096)
val Mist = Color(0xFFF5F7FA)
val Line = Color(0xFFE4EAF0)

val StatusGreen = Color(0xFF20B77A)
val StatusBlue = Color(0xFF6C9EEB)
val StatusRed = Color(0xFFE85D75)
val StatusAmber = Color(0xFFF4B860)

val StatusGreenSoft = Color(0xFFDFF5EA)
val StatusBlueSoft = Color(0xFFE3EDFC)
val StatusRedSoft = Color(0xFFFBE4E8)
val StatusAmberSoft = Color(0xFFFDEFD9)

fun TaskStatus.accent(): Color = when (this) {
    TaskStatus.COMPLETED -> StatusGreen
    TaskStatus.IN_PROGRESS -> StatusBlue
    TaskStatus.NOT_COMPLETED -> StatusRed
    TaskStatus.FIXED -> StatusAmber
}

fun TaskStatus.softBackground(): Color = when (this) {
    TaskStatus.COMPLETED -> StatusGreenSoft
    TaskStatus.IN_PROGRESS -> StatusBlueSoft
    TaskStatus.NOT_COMPLETED -> StatusRedSoft
    TaskStatus.FIXED -> StatusAmberSoft
}
