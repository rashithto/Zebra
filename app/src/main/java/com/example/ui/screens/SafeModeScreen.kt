package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Plain, zero-dependency recovery screen shown when Launch crashes twice in a row
 * during startup. Intentionally avoids ViewModel, Room, DataStore, and custom fonts.
 */
@Composable
fun SafeModeScreen(
  stackTrace: String,
  onResetAllData: () -> Unit,
  onStartNormally: () -> Unit
) {
  val context = LocalContext.current
  var copied by remember { mutableStateOf(false) }

  val bg = Color(0xFF0A0A0A)
  val card = Color(0xFF161616)
  val outline = Color(0xFF2E2E2E)
  val fg = Color(0xFFF5F5F5)
  val muted = Color(0xFFA0A0A0)
  val accent = Color(0xFFD71921)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(bg)
      .windowInsetsPadding(WindowInsets.statusBars)
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(20.dp)
      .testTag("safe_mode_screen"),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    Text(
      text = "Launch Safe Mode",
      fontFamily = FontFamily.SansSerif,
      fontWeight = FontWeight.Bold,
      fontSize = 24.sp,
      color = fg
    )
    Text(
      text = "Launch crashed twice in a row during startup. Services are paused so you can inspect the error or reset app data.",
      fontFamily = FontFamily.SansSerif,
      fontSize = 14.sp,
      lineHeight = 20.sp,
      color = muted
    )

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .clip(RoundedCornerShape(12.dp))
        .background(card)
        .border(1.dp, outline, RoundedCornerShape(12.dp))
        .verticalScroll(rememberScrollState())
        .horizontalScroll(rememberScrollState())
        .padding(12.dp)
    ) {
      Text(
        text = stackTrace.ifBlank { "No stack trace was recorded." },
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        color = fg
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      OutlinedButton(
        onClick = {
          runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Launch crash", stackTrace))
            copied = true
          }
        },
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("safe_mode_copy_button")
      ) {
        Text(
          text = if (copied) "Copied" else "Copy",
          color = if (copied) accent else fg,
          fontFamily = FontFamily.SansSerif
        )
      }
      OutlinedButton(
        onClick = {
          runCatching {
            val share = Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_SUBJECT, "Launch crash report")
              putExtra(Intent.EXTRA_TEXT, stackTrace)
            }
            context.startActivity(
              Intent.createChooser(share, "Share crash report")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
          }
        },
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .testTag("safe_mode_share_button")
      ) {
        Text(text = "Share", color = fg, fontFamily = FontFamily.SansSerif)
      }
    }

    Button(
      onClick = onStartNormally,
      colors = ButtonDefaults.buttonColors(containerColor = fg, contentColor = bg),
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .testTag("safe_mode_start_normally_button")
    ) {
      Text(
        text = "Start normally",
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold
      )
    }

    Button(
      onClick = onResetAllData,
      colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .testTag("safe_mode_reset_button")
    ) {
      Text(
        text = "Reset all app data",
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold
      )
    }
    Spacer(Modifier.height(4.dp))
  }
}
