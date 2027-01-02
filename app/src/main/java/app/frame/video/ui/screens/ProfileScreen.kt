package app.frame.video.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.frame.video.ui.components.FrameButton
import app.frame.video.ui.theme.frameColors
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private suspend fun importProfilePhoto(context: Context, uri: Uri, previousDraft: String?): Pair<String, Int?>? =
    withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "profile").apply { mkdirs() }
        val target = File(dir, "avatar_${System.currentTimeMillis()}.jpg")
        val copied = try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } != null
        } catch (_: Exception) {
            false
        }
        if (!copied) {
            target.delete()
            return@withContext null
        }
        if (!previousDraft.isNullOrBlank() && previousDraft != target.absolutePath) {
            runCatching { File(previousDraft).delete() }
        }
        val hue = try {
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(target.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 256 || bounds.outHeight / sample > 256) sample *= 2
            val bitmap = BitmapFactory.decodeFile(
                target.absolutePath,
                android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
            )
            if (bitmap == null) null else {
                val pixel = bitmap.scaleHuePixel()
                bitmap.recycle()
                pixel
            }
        } catch (_: Exception) {
            null
        }
        target.absolutePath to hue
    }

private fun android.graphics.Bitmap.scaleHuePixel(): Int? {
    val scaled = android.graphics.Bitmap.createScaledBitmap(this, 1, 1, true)
    val color = scaled.getPixel(0, 0)
    if (scaled !== this) scaled.recycle()
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color, hsv)
    if (hsv[1] < 0.06f) return null
    return hsv[0].roundToInt().coerceIn(0, 359)
}

@Composable
fun ProfileScreen(
    currentName: String,
    currentPhotoPath: String,
    currentPhotoHue: Int?,
    onBack: () -> Unit,
    onSave: (name: String, photoPath: String, photoHue: Int?) -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = frameColors
    val signedIn = currentName.isNotBlank()
    var draftName by remember { mutableStateOf(currentName) }
    var draftPhoto by remember { mutableStateOf(currentPhotoPath) }
    var draftNewPhoto by remember { mutableStateOf(false) }
    var draftHue by remember { mutableStateOf(currentPhotoHue) }
    var nameError by remember { mutableStateOf("") }
    var loadingPhoto by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        loadingPhoto = true
        scope.launch {
            val result = importProfilePhoto(
                context = context,
                uri = uri,
                previousDraft = if (draftNewPhoto) draftPhoto else null
            )
            loadingPhoto = false
            if (result != null) {
                draftPhoto = result.first
                draftHue = result.second
                draftNewPhoto = true
            }
        }
    }

    fun submit() {
        if (saving) return
        val clean = draftName.trim()
        if (clean.isEmpty()) {
            nameError = "Enter your name to continue."
            return
        }
        nameError = ""
        saving = true
        onSave(clean, draftPhoto, draftHue)
    }

    Column(
        Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 24.dp)
    ) {
        Box(
            Modifier.height(44.dp).clickable(onClickLabel = "Back", onClick = onBack).padding(end = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text("← Back", color = colors.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            if (signedIn) "Edit profile" else "Create your account",
            color = colors.fg,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text("Your profile stays on this device.", color = colors.dim, fontSize = 14.sp)
        Spacer(Modifier.height(20.dp))
        Box(
            Modifier.size(112.dp).align(Alignment.CenterHorizontally).clip(CircleShape)
                .background(colors.accent)
                .clickable(enabled = !loadingPhoto, onClickLabel = "Choose profile photo") {
                    picker.launch("image/*")
                },
            contentAlignment = Alignment.Center
        ) {
            if (draftPhoto.isNotBlank()) {
                AsyncImage(
                    model = File(draftPhoto),
                    contentDescription = "Chosen profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    if (loadingPhoto) "Loading…" else "Add photo",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (draftPhoto.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Tap photo to change",
                color = colors.dim,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(24.dp))
        Text("Name", color = colors.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = draftName,
            onValueChange = { draftName = it.take(60) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Your name", color = colors.dim.copy(alpha = 0.7f)) },
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.card,
                unfocusedContainerColor = colors.card,
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.line,
                focusedTextColor = colors.fg,
                unfocusedTextColor = colors.fg,
                cursorColor = colors.accent
            )
        )
        Spacer(Modifier.height(4.dp))
        Text(
            nameError,
            color = if (colors.isDark) colors.accentText else Color(0xFFB4233C),
            fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().height(20.dp)
        )
        Spacer(Modifier.height(4.dp))
        FrameButton(
            text = if (signedIn) "Save changes" else "Create account",
            onClick = ::submit,
            enabled = !saving && !loadingPhoto,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        )
        if (signedIn) {
            Spacer(Modifier.height(32.dp))
            Box(
                Modifier.fillMaxWidth().height(48.dp).clickable(enabled = !saving, onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Text("Remove profile", color = colors.accentText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
