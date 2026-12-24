package com.solwhalelabs.passgen.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solwhalelabs.passgen.core.EntropyMath
import com.solwhalelabs.passgen.core.PassphraseGenerator
import com.solwhalelabs.passgen.core.PassphraseOptions
import com.solwhalelabs.passgen.core.PasswordGenerator
import com.solwhalelabs.passgen.core.PasswordOptions
import com.solwhalelabs.passgen.core.Separator
import com.solwhalelabs.passgen.core.TokenGenerator
import com.solwhalelabs.passgen.core.TokenKind
import kotlinx.coroutines.delay

enum class Tab(val label: String) { PASSWORD("Password"), PASSPHRASE("Passphrase"), TOKENS("Tokens") }

const val WIPE_SECONDS = 30

/** Clipboard state shared by all tabs: last copied value and auto-wipe countdown. */
class ClipboardState {
    var copiedValue by mutableStateOf<String?>(null)
    var secondsLeft by mutableIntStateOf(0)
    var autoWipe by mutableStateOf(true)
    var generation by mutableIntStateOf(0)

    fun onCopied(value: String) {
        copiedValue = value
        secondsLeft = if (autoWipe) WIPE_SECONDS else 0
        generation++
    }

    fun clear() {
        copiedValue = null
        secondsLeft = 0
    }
}

@Composable
fun PassGenApp(
    words: List<String>,
    onCopy: (String) -> Unit,
    onWipeClipboard: (String) -> Unit,
    onClipboardMatches: (String) -> Boolean,
    onSetScreenshotBlock: (Boolean) -> Unit,
) {
    var tab by remember { mutableStateOf(Tab.PASSWORD) }
    val clipboard = remember { ClipboardState() }
    var blockScreenshots by remember { mutableStateOf(true) }

    LaunchedEffect(clipboard.generation) {
        val value = clipboard.copiedValue ?: return@LaunchedEffect
        if (!clipboard.autoWipe) return@LaunchedEffect
        while (clipboard.secondsLeft > 0) {
            delay(1000)
            clipboard.secondsLeft -= 1
        }
        onWipeClipboard(value)
        clipboard.clear()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PassGenColors.Canvas)
            .windowInsetsPadding(WindowInsets.systemBars),
    ) {
        TopHeaderBar()
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (tab) {
                Tab.PASSWORD -> PasswordTab(clipboard, onCopy)
                Tab.PASSPHRASE -> PassphraseTab(words, clipboard, onCopy)
                Tab.TOKENS -> TokensTab(
                    clipboard = clipboard,
                    onCopy = onCopy,
                    blockScreenshots = blockScreenshots,
                    onToggleScreenshots = {
                        blockScreenshots = it
                        onSetScreenshotBlock(it)
                    },
                )
            }
            ClipboardStatusCard(clipboard, onWipeClipboard, onClipboardMatches)
            Footer()
            Spacer(Modifier.height(4.dp))
        }
        BottomTabBar(tab) { tab = it }
    }
}

@Composable
fun TopHeaderBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("SolWhale PassGen", color = PassGenColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text("Offline generator", color = PassGenColors.TextMuted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(PassGenColors.SurfaceCard)
                .border(1.dp, PassGenColors.Hairline, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text("On-device", color = PassGenColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun BottomTabBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PassGenColors.SurfaceLow)
            .border(BorderStroke(1.dp, PassGenColors.Hairline))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Tab.entries.forEach { t ->
            val isSelected = t == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) PassGenColors.SurfaceElevated else Color.Transparent)
                    .border(1.dp, if (isSelected) PassGenColors.HairlineStrong else Color.Transparent, RoundedCornerShape(50))
                    .clickable { onSelect(t) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    t.label,
                    color = if (isSelected) PassGenColors.TextPrimary else PassGenColors.TextMuted,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
fun MonochromeCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PassGenColors.SurfaceCard)
            .border(1.dp, PassGenColors.Hairline, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
fun SectionLabel(text: String) {
    Text(text.uppercase(), color = PassGenColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
}

@Composable
fun OutputCard(value: String, bits: Double) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PassGenColors.SurfaceLow)
            .border(1.dp, PassGenColors.HairlineStrong, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            value,
            color = PassGenColors.TextPrimary,
            fontSize = if (value.length > 70) 14.sp else 18.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = if (value.length > 70) 20.sp else 26.sp,
        )
        StrengthRow(bits)
    }
}

@Composable
fun StrengthRow(bits: Double) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Entropy", color = PassGenColors.TextMuted, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(EntropyMath.formatBits(bits), color = PassGenColors.TextPrimary, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(PassGenColors.Hairline),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(EntropyMath.meterFraction(bits))
                    .height(4.dp)
                    .background(PassGenColors.TextPrimary),
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Crack time", color = PassGenColors.TextMuted, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(EntropyMath.crackTime(bits), color = PassGenColors.TextPrimary, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
        }
        Text(
            EntropyMath.strengthLabel(bits) + " · offline guessing at 100 billion per second",
            color = PassGenColors.TextMuted,
            fontSize = 11.sp,
        )
    }
}

@Composable
fun ActionRow(onRegenerate: () -> Unit, onCopy: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .border(1.dp, PassGenColors.HairlineStrong, RoundedCornerShape(50))
                .clickable { onRegenerate() },
            contentAlignment = Alignment.Center,
        ) {
            Text("Regenerate", color = PassGenColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .background(PassGenColors.ButtonPrimaryBg)
                .clickable { onCopy() },
            contentAlignment = Alignment.Center,
        ) {
            Text("Copy", color = PassGenColors.ButtonPrimaryFg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun ToggleRow(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled) { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = if (enabled) PassGenColors.TextSecondary else PassGenColors.TextMuted,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = if (enabled) onChange else null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PassGenColors.Canvas,
                checkedTrackColor = PassGenColors.TextPrimary,
                uncheckedThumbColor = PassGenColors.TextMuted,
                uncheckedTrackColor = PassGenColors.SurfaceElevated,
                uncheckedBorderColor = PassGenColors.HairlineStrong,
            ),
        )
    }
}

@Composable
fun SliderRow(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = PassGenColors.TextSecondary, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text(value.toString(), color = PassGenColors.TextPrimary, fontSize = 15.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt().coerceIn(range.first, range.last)) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first - 1).coerceAtLeast(0),
            colors = SliderDefaults.colors(
                thumbColor = PassGenColors.TextPrimary,
                activeTrackColor = PassGenColors.TextPrimary,
                inactiveTrackColor = PassGenColors.HairlineStrong,
            ),
        )
    }
}

@Composable
fun ChoicePills(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) PassGenColors.TextPrimary else PassGenColors.SurfaceElevated)
                    .border(1.dp, if (selected) PassGenColors.TextPrimary else PassGenColors.Hairline, RoundedCornerShape(12.dp))
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (selected) PassGenColors.Canvas else PassGenColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun ClipboardStatusCard(
    clipboard: ClipboardState,
    onWipeClipboard: (String) -> Unit,
    onClipboardMatches: (String) -> Boolean,
) {
    val value = clipboard.copiedValue ?: return
    MonochromeCard {
        SectionLabel("Clipboard")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (clipboard.autoWipe) "Copied · auto-wipe in " + clipboard.secondsLeft + "s" else "Copied · auto-wipe off",
                color = PassGenColors.TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .border(1.dp, PassGenColors.HairlineStrong, RoundedCornerShape(50))
                    .clickable {
                        onWipeClipboard(value)
                        clipboard.clear()
                    }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("Wipe Now", color = PassGenColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        if (!onClipboardMatches(value) && clipboard.secondsLeft == 0 && clipboard.autoWipe) {
            Text("Clipboard cleared.", color = PassGenColors.TextMuted, fontSize = 12.sp)
        }
    }
}

@Composable
fun Footer() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("© 2026 SolWhale Labs.", color = PassGenColors.TextMuted, fontSize = 12.sp)
    }
}

@Composable
fun PasswordTab(clipboard: ClipboardState, onCopy: (String) -> Unit) {
    val generator = remember { PasswordGenerator() }
    var options by remember { mutableStateOf(PasswordOptions()) }
    var nonce by remember { mutableIntStateOf(0) }
    val password = remember(options, nonce) { generator.generate(options) }
    val bits = PasswordGenerator.entropyBits(options)

    OutputCard(password, bits)
    ActionRow(onRegenerate = { nonce++ }, onCopy = {
        onCopy(password)
        clipboard.onCopied(password)
    })
    MonochromeCard {
        SectionLabel("Length")
        SliderRow("Characters", options.length, PasswordGenerator.MIN_LENGTH..PasswordGenerator.MAX_LENGTH) {
            options = options.copy(length = it)
        }
    }
    MonochromeCard {
        SectionLabel("Character sets")
        fun canTurnOff(isOn: Boolean) = !isOn || PasswordGenerator.enabledSetCount(options) > 1
        ToggleRow("Uppercase (A–Z)", options.uppercase, canTurnOff(options.uppercase)) { options = options.copy(uppercase = it) }
        ToggleRow("Lowercase (a–z)", options.lowercase, canTurnOff(options.lowercase)) { options = options.copy(lowercase = it) }
        ToggleRow("Digits (0–9)", options.digits, canTurnOff(options.digits)) { options = options.copy(digits = it) }
        ToggleRow("Symbols (!@#$%^&*…)", options.symbols, canTurnOff(options.symbols)) { options = options.copy(symbols = it) }
        ToggleRow("Exclude ambiguous (0 O o 1 l I |)", options.excludeAmbiguous) { options = options.copy(excludeAmbiguous = it) }
        Text("Pool size: " + PasswordGenerator.poolSize(options) + " characters", color = PassGenColors.TextMuted, fontSize = 12.sp)
    }
}

@Composable
fun PassphraseTab(words: List<String>, clipboard: ClipboardState, onCopy: (String) -> Unit) {
    val generator = remember(words) { PassphraseGenerator(words) }
    var options by remember { mutableStateOf(PassphraseOptions()) }
    var nonce by remember { mutableIntStateOf(0) }
    val phrase = remember(options, nonce) { generator.generate(options) }
    val bits = generator.entropyBits(options)

    OutputCard(phrase, bits)
    ActionRow(onRegenerate = { nonce++ }, onCopy = {
        onCopy(phrase)
        clipboard.onCopied(phrase)
    })
    MonochromeCard {
        SectionLabel("Words")
        SliderRow("Word count", options.wordCount, PassphraseGenerator.MIN_WORDS..PassphraseGenerator.MAX_WORDS) {
            options = options.copy(wordCount = it)
        }
        Text("Wordlist: " + generator.wordlistSize + " words, bundled offline", color = PassGenColors.TextMuted, fontSize = 12.sp)
    }
    MonochromeCard {
        SectionLabel("Separator")
        val seps = Separator.entries
        ChoicePills(seps.map { it.label }, seps.indexOf(options.separator)) { options = options.copy(separator = seps[it]) }
        ToggleRow("Capitalise words", options.capitalise) { options = options.copy(capitalise = it) }
        ToggleRow("Append random digit", options.appendDigit) { options = options.copy(appendDigit = it) }
    }
}

@Composable
fun TokensTab(
    clipboard: ClipboardState,
    onCopy: (String) -> Unit,
    blockScreenshots: Boolean,
    onToggleScreenshots: (Boolean) -> Unit,
) {
    val generator = remember { TokenGenerator() }
    var kind by remember { mutableStateOf(TokenKind.HEX_256) }
    var pinDigits by remember { mutableIntStateOf(6) }
    var nonce by remember { mutableIntStateOf(0) }
    val token = remember(kind, pinDigits, nonce) { generator.generate(kind, pinDigits) }
    val bits = generator.entropyOf(kind, pinDigits)

    OutputCard(token, bits)
    ActionRow(onRegenerate = { nonce++ }, onCopy = {
        onCopy(token)
        clipboard.onCopied(token)
    })
    MonochromeCard {
        SectionLabel("Token type")
        val kinds = TokenKind.entries
        kinds.chunked(2).forEach { rowKinds ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowKinds.forEach { k ->
                    val selected = k == kind
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) PassGenColors.TextPrimary else PassGenColors.SurfaceElevated)
                            .border(1.dp, if (selected) PassGenColors.TextPrimary else PassGenColors.Hairline, RoundedCornerShape(12.dp))
                            .clickable { kind = k },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            k.label,
                            color = if (selected) PassGenColors.Canvas else PassGenColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
                if (rowKinds.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (kind == TokenKind.PIN) {
            Text("PIN length", color = PassGenColors.TextSecondary, fontSize = 14.sp)
            val lengths = TokenGenerator.PIN_LENGTHS
            ChoicePills(lengths.map { it.toString() + " digits" }, lengths.indexOf(pinDigits)) { pinDigits = lengths[it] }
        }
    }
    MonochromeCard {
        SectionLabel("Device controls")
        ToggleRow("Block screenshots (FLAG_SECURE)", blockScreenshots, onChange = onToggleScreenshots)
        ToggleRow("Auto-wipe clipboard (30s)", clipboard.autoWipe) {
            clipboard.autoWipe = it
            if (!it) clipboard.secondsLeft = 0
        }
    }
    MonochromeCard {
        SectionLabel("Privacy")
        PrivacyLine("Zero network permissions. Nothing leaves this device.")
        PrivacyLine("Zero history written to disk. Generated values live only in memory.")
        PrivacyLine("Backups are disabled (allowBackup=\"false\").")
        PrivacyLine("Privacy Policy: solwhalelabs.com/privacy/")
        PrivacyLine("Support: hello@solwhalelabs.com")
    }
}

@Composable
fun PrivacyLine(text: String) {
    Text(text, color = PassGenColors.TextSecondary, fontSize = 13.sp, lineHeight = 18.sp)
}
