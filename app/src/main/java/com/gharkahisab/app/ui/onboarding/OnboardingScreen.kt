package com.gharkahisab.app.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gharkahisab.app.domain.model.BillingCycleType
import com.gharkahisab.app.domain.model.HouseholdTemplates
import com.gharkahisab.app.i18n.Strings
import com.gharkahisab.app.motion.LocalMotionSettings
import com.gharkahisab.app.ui.components.GharLogoMark
import com.gharkahisab.app.ui.components.MatteCard
import com.gharkahisab.app.ui.components.MoreLanguagesDialog
import com.gharkahisab.app.ui.components.ServiceGlyph
import com.gharkahisab.app.ui.components.globalModalBlur
import com.gharkahisab.app.ui.theme.LocalMattePalette

@Composable
fun OnboardingScreen(
    initialLang: String,
    onLanguageChanged: (String) -> Unit,
    onComplete: (lang: String, householdName: String, cycleType: BillingCycleType, templates: Set<String>) -> Unit
) {
    val p = LocalMattePalette.current
    val motion = LocalMotionSettings.current

    var step by remember { mutableIntStateOf(0) } // 0 = Language ONLY, 1 = Name & Cycle, 2 = Starter Services
    var lang by remember { mutableStateOf(initialLang) }
    var houseName by remember { mutableStateOf("") }
    var cycleType by remember { mutableStateOf(BillingCycleType.ON_PAYMENT) }
    var selectedTemplates by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMoreLangs by remember { mutableStateOf(false) }

    val s = remember(lang) { Strings.forCode(lang) }
    val selectedLangOption = remember(lang) { Strings.supportedLanguages.firstOrNull { it.code == lang } ?: Strings.supportedLanguages.first() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
            .globalModalBlur(showMoreLangs, motion.modalBlurRadius)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 18.dp)
        ) {
            // Clean step header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(p.card)
                            .border(1.dp, p.border, CircleShape)
                            .clickable { step -= 1 },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = p.ink, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Spacer(Modifier.size(40.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(3) { idx ->
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (idx == step) p.brand else p.border)
                                .then(if (idx == step) Modifier.size(width = 24.dp, height = 6.dp) else Modifier.size(6.dp))
                        )
                    }
                }
                Text("${step + 1}/3", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.muted)
            }

            Spacer(Modifier.height(22.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { it / 4 } + fadeOut())
                    }
                },
                modifier = Modifier.weight(1f),
                label = "onboardingStep"
            ) { currentStep ->
                when (currentStep) {
                    // STEP 1/3: Ultra-clean Language Selector ONLY
                    0 -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            GharLogoMark(size = 82.dp)
                            Spacer(Modifier.height(18.dp))
                            Text(
                                text = "GharKaHisab",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = p.ink,
                                letterSpacing = (-0.5).sp
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "100% Offline Household Ledger",
                                fontSize = 13.sp,
                                color = p.muted
                            )

                            Spacer(Modifier.height(34.dp))
                            Text(
                                text = s.chooseLanguage,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = p.ink
                            )
                            Spacer(Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                listOf("en" to "English", "hi" to "हिन्दी").forEach { (code, label) ->
                                    val active = lang == code
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(68.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(if (active) p.ink else p.card)
                                            .border(
                                                width = if (active) 2.dp else 1.dp,
                                                color = if (active) p.ink else p.border,
                                                shape = RoundedCornerShape(20.dp)
                                            )
                                            .clickable {
                                                lang = code
                                                onLanguageChanged(code)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (active) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, tint = p.brand, modifier = Modifier.size(18.dp))
                                            }
                                            Text(
                                                text = label,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (active) p.bg else p.ink
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(p.elev)
                                    .border(1.dp, p.border, RoundedCornerShape(16.dp))
                                    .clickable { showMoreLangs = true }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.Language, contentDescription = null, tint = p.muted, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (lang != "en" && lang != "hi") "${selectedLangOption.nativeName} · ${selectedLangOption.englishName}" else s.moreLanguages,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = p.ink
                                    )
                                }
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = p.muted)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Marathi · Gujarati · Bengali · Tamil · Telugu · Kannada · Malayalam · Punjabi",
                                fontSize = 10.sp,
                                color = p.soft
                            )
                        }
                    }

                    // STEP 2/3: Household Name + Default Billing Cycle
                    1 -> {
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(s.ledgerTitle, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = p.ink)
                                Text(s.ledgerSubtitle, fontSize = 13.sp, color = p.muted)
                            }

                            OutlinedTextField(
                                value = houseName,
                                onValueChange = { houseName = it },
                                singleLine = true,
                                label = { Text("Home / Family Name (optional)") },
                                placeholder = { Text("My Home") },
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = p.card,
                                    unfocusedContainerColor = p.card,
                                    focusedBorderColor = p.brand,
                                    unfocusedBorderColor = p.border
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(s.defaultRuleLabel, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.ink)
                                val rules = listOf(
                                    Triple(BillingCycleType.ON_PAYMENT, "On Payment (Recommended)", "Close the bill whenever you pay and start fresh from the next day."),
                                    Triple(BillingCycleType.MONTH_END, "Month End", "Tracks from the 1st to the last day of each calendar month."),
                                    Triple(BillingCycleType.CUSTOM_DAY, "Custom Date", "Rolls over on your chosen billing day each month.")
                                )
                                rules.forEach { (type, title, desc) ->
                                    val active = cycleType == type
                                    MatteCard(
                                        containerColor = if (active) p.brandBg else p.card,
                                        borderColor = if (active) p.brand else p.border,
                                        onClick = { cycleType = type }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.ink)
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(if (active) p.brand else Color.Transparent)
                                                    .border(1.5.dp, if (active) p.brand else p.soft, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(desc, fontSize = 12.sp, color = p.muted, lineHeight = 16.sp)
                                    }
                                }
                            }
                        }
                    }

                    // STEP 3/3: Pre-built Household Starter Templates (all optional, starts at ₹0)
                    else -> {
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(s.pickServicesTitle, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = p.ink)
                                Text("Optional — starts completely clean at ₹0. Set your own prices inside.", fontSize = 13.sp, color = p.muted)
                            }
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(HouseholdTemplates.all, key = { it.key }) { tpl ->
                                    val selected = tpl.key in selectedTemplates
                                    val name = if (lang == "hi") tpl.nameHi else tpl.nameEn
                                    val unitTxt = if (tpl.engine == com.gharkahisab.app.domain.model.ServiceEngine.MONTHLY) "Monthly salary" else "Unit: ${tpl.unitLabel}"
                                    MatteCard(
                                        containerColor = if (selected) p.brandBg else p.card,
                                        borderColor = if (selected) p.brand else p.border,
                                        onClick = {
                                            selectedTemplates = if (selected) {
                                                selectedTemplates - tpl.key
                                            } else {
                                                selectedTemplates + tpl.key
                                            }
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            ServiceGlyph(tpl.key, size = 42.dp, tint = if (selected) p.brand else p.ink)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.ink)
                                                Text("${tpl.engine.label} · $unitTxt · Set rate inside", fontSize = 12.sp, color = p.muted)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(if (selected) p.brand else Color.Transparent)
                                                    .border(1.5.dp, if (selected) p.brand else p.soft, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    when (step) {
                        0 -> step = 1
                        1 -> step = 2
                        else -> onComplete(lang, houseName, cycleType, selectedTemplates)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.brand, contentColor = Color.White)
            ) {
                Text(
                    text = when (step) {
                        0 -> s.continueText
                        1 -> s.nextServices
                        else -> s.startApp
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showMoreLangs) {
        MoreLanguagesDialog(
            selectedCode = lang,
            strings = s,
            onSelect = {
                lang = it
                onLanguageChanged(it)
            },
            onDismiss = { showMoreLangs = false }
        )
    }
}
