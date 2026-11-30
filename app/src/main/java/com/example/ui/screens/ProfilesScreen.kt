package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AiProvider
import com.example.data.AiSettings
import com.example.data.AiTutorService
import com.example.domain.BiologicalSex
import com.example.domain.DeliveryType
import com.example.domain.DiastasisProtectionLevel
import com.example.domain.FitnessLevel
import com.example.domain.StudentProfile
import com.example.domain.TrainingGoal
import com.example.ui.components.ChoicePill
import com.example.ui.components.ControlShape
import com.example.ui.components.Panel
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProfileBadge
import com.example.ui.components.QuietButton
import com.example.ui.components.ScreenGutter
import com.example.ui.components.ScreenTitle
import com.example.ui.components.SectionHeading
import com.example.ui.components.Stepper
import com.example.ui.theme.AmberSoftContainer
import com.example.ui.theme.AnatomicalCrimson
import com.example.ui.theme.ClinicalSage
import com.example.ui.theme.EditorialHairline
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.OnAmberSoft
import com.example.ui.theme.SoftLinen
import com.example.ui.viewmodel.MediaLibraryState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilesScreen(
    profiles: List<StudentProfile>,
    activeProfile: StudentProfile?,
    userEmail: String?,
    isLocalMode: Boolean,
    aiSettings: AiSettings,
    mediaState: MediaLibraryState,
    appVersion: String,
    onSelectProfile: (String) -> Unit,
    onSaveProfile: (StudentProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onSaveAiSettings: (AiSettings) -> Unit,
    onDownloadMedia: () -> Unit,
    onClearMedia: () -> Unit,
    onSignOut: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editing by remember { mutableStateOf<StudentProfile?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<StudentProfile?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenGutter, end = ScreenGutter, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "title") {
            ScreenTitle(title = "Perfis", subtitle = "Um perfil para cada pessoa. Toque para escolher quem treina agora.")
        }

        items(profiles, key = { it.id }) { profile ->
            ProfileRow(
                profile = profile,
                active = profile.id == activeProfile?.id,
                onSelect = { onSelectProfile(profile.id) },
                onEdit = {
                    editing = profile
                    showEditor = true
                },
                onDelete = { deleteCandidate = profile }
            )
        }

        item(key = "add") {
            QuietButton(
                text = "Adicionar perfil",
                icon = Icons.Rounded.Add,
                onClick = {
                    editing = null
                    showEditor = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_profile_button")
            )
        }

        item(key = "ai_heading") { SectionHeading("Inteligência artificial") }
        item(key = "ai") { AiSettingsPanel(settings = aiSettings, onSave = onSaveAiSettings) }

        item(key = "media_heading") { SectionHeading("Vídeos dos exercícios") }
        item(key = "media") { MediaPanel(state = mediaState, onDownload = onDownloadMedia, onClear = onClearMedia) }

        item(key = "account_heading") { SectionHeading("Seus dados") }
        item(key = "account") {
            Panel {
                if (isLocalMode) {
                    Text("Guardados só neste celular", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Perfis, treinos e histórico ficam no aparelho. Entre com o Google para usar os dados da nuvem e sincronizar com outro celular.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    QuietButton(
                        text = "Entrar com o Google",
                        onClick = onSignIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("switch_to_cloud_button")
                    )
                } else {
                    Text("Sincronizados na nuvem", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = userEmail ?: "Conta Google conectada",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    QuietButton(
                        text = "Sair da conta",
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    )
                }
            }
        }

        item(key = "version") {
            Text(
                text = "Treinos JM $appVersion",
                style = MaterialTheme.typography.labelSmall,
                color = MutedAsh,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }

    if (showEditor) {
        ModalBottomSheet(
            onDismissRequest = { showEditor = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background
        ) {
            ProfileEditorSheet(
                initial = editing,
                onCancel = { showEditor = false },
                onSave = { profile ->
                    showEditor = false
                    onSaveProfile(profile)
                }
            )
        }
    }

    deleteCandidate?.let { candidate ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Remover ${candidate.firstName}?") },
            text = { Text("O perfil sai da lista. Treinos e histórico já registrados continuam guardados.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteProfile(candidate.id)
                    deleteCandidate = null
                }) { Text("Remover", color = AnatomicalCrimson) }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Manter") } }
        )
    }
}

@Composable
private fun ProfileRow(
    profile: StudentProfile,
    active: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Panel(
        contentPadding = PaddingValues(start = 14.dp, end = 4.dp, top = 14.dp, bottom = 14.dp),
        onClick = onSelect,
        modifier = Modifier.testTag("profile_card_${profile.id}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ProfileBadge(name = profile.name, sex = profile.sexEnum, size = 52.dp, selected = active)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(profile.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${profile.age} anos · ${profile.heightCm} cm · ${"%.0f".format(profile.weightKg)} kg",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${profile.levelEnum.labelPt} · ${profile.goalEnum.labelPt}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (profile.postpartumFilterEnabled) {
                    Text(
                        text = "Proteção pós-parto ${profile.protectionEnum.labelPt.lowercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = OnAmberSoft
                    )
                }
                if (active) {
                    Text("Treinando agora", style = MaterialTheme.typography.labelMedium, color = ClinicalSage)
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = "Editar ${profile.firstName}", tint = MutedAsh)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remover ${profile.firstName}", tint = MutedAsh)
            }
        }
    }
}

@Composable
private fun AiSettingsPanel(settings: AiSettings, onSave: (AiSettings) -> Unit) {
    var provider by remember(settings) { mutableStateOf(settings.provider) }
    var apiKey by remember(settings) { mutableStateOf(settings.claudeApiKey) }
    var model by remember(settings) { mutableStateOf(settings.claudeModel) }
    var showKey by remember { mutableStateOf(false) }
    val changed = provider != settings.provider || apiKey.trim() != settings.claudeApiKey || model != settings.claudeModel

    Panel(modifier = Modifier.testTag("ai_settings_panel")) {
        Text(
            text = "O treino é montado no próprio celular, sem IA e sem espera. A IA responde às dúvidas do tutor e cria fichas de aparelhos novos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoicePill(
                label = "Google",
                detail = "Sem chave",
                selected = provider == AiProvider.GOOGLE,
                onClick = { provider = AiProvider.GOOGLE },
                modifier = Modifier.weight(1f)
            )
            ChoicePill(
                label = "Claude",
                detail = "Com sua chave",
                selected = provider == AiProvider.CLAUDE,
                onClick = { provider = AiProvider.CLAUDE },
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_provider_claude")
            )
        }

        if (provider == AiProvider.CLAUDE) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "A assinatura do Claude não funciona dentro de aplicativos: é preciso uma chave de API criada em platform.claude.com. Planos Max incluem créditos de API mensais. A chave fica só neste celular.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it.take(300) },
                label = { Text("Chave da API do Claude") },
                singleLine = true,
                shape = ControlShape,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showKey) "Esconder chave" else "Mostrar chave"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("claude_api_key_field")
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoicePill(
                    label = "Opus 5.5",
                    detail = "Mais capaz",
                    selected = model == AiTutorService.CLAUDE_DEFAULT_MODEL,
                    onClick = { model = AiTutorService.CLAUDE_DEFAULT_MODEL },
                    modifier = Modifier.weight(1f)
                )
                ChoicePill(
                    label = "Haiku 5.5",
                    detail = "Mais rápido",
                    selected = model == AiTutorService.CLAUDE_FAST_MODEL,
                    onClick = { model = AiTutorService.CLAUDE_FAST_MODEL },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (changed) {
            Spacer(modifier = Modifier.height(16.dp))
            PrimaryButton(
                text = "Salvar",
                icon = Icons.Rounded.Check,
                enabled = provider == AiProvider.GOOGLE || apiKey.isNotBlank(),
                onClick = { onSave(AiSettings(provider = provider, claudeApiKey = apiKey.trim(), claudeModel = model)) },
                modifier = Modifier.testTag("save_ai_settings_button")
            )
        }
    }
}

@Composable
private fun MediaPanel(state: MediaLibraryState, onDownload: () -> Unit, onClear: () -> Unit) {
    val megabytes = state.storedBytes / (1024.0 * 1024.0)
    Panel(modifier = Modifier.testTag("media_panel")) {
        Text(
            text = if (state.storedFiles == 0) {
                "Nenhum vídeo guardado ainda"
            } else {
                "${state.storedFiles} arquivos guardados (${"%.1f".format(megabytes).replace('.', ',')} MB)"
            },
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Os vídeos vêm da internet na primeira vez que o exercício aparece e ficam no celular. Baixe tudo de casa para não depender do sinal da academia.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))
        if (state.downloading) {
            LinearProgressIndicator(
                progress = { if (state.total > 0) state.done.toFloat() / state.total else 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = ClinicalSage,
                trackColor = SoftLinen,
                drawStopIndicator = {}
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Baixando ${state.done} de ${state.total}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietButton(
                    text = "Baixar todos",
                    onClick = onDownload,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("download_media_button")
                )
                if (state.storedFiles > 0) {
                    QuietButton(text = "Apagar", onClick = onClear, modifier = Modifier.weight(0.7f))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileEditorSheet(
    initial: StudentProfile?,
    onCancel: () -> Unit,
    onSave: (StudentProfile) -> Unit
) {
    val base = initial ?: StudentProfile()
    var name by remember { mutableStateOf(base.name) }
    var sex by remember { mutableStateOf(base.sexEnum) }
    var age by remember { mutableStateOf(if (initial != null) base.age.toString() else "") }
    var height by remember { mutableStateOf(if (initial != null) base.heightCm.toString() else "") }
    var weight by remember { mutableStateOf(if (initial != null) "%.0f".format(base.weightKg) else "") }
    var level by remember { mutableStateOf(base.levelEnum) }
    var goal by remember { mutableStateOf(base.goalEnum) }
    var postpartum by remember { mutableStateOf(base.postpartumFilterEnabled) }
    var delivery by remember {
        mutableStateOf(if (base.deliveryEnum == DeliveryType.NONE) DeliveryType.CESAREAN else base.deliveryEnum)
    }
    var months by remember { mutableIntStateOf(if (base.monthsPostpartum > 0) base.monthsPostpartum else 4) }
    var protection by remember {
        mutableStateOf(
            if (base.protectionEnum == DiastasisProtectionLevel.NONE) DiastasisProtectionLevel.ACTIVE_RECOVERY else base.protectionEnum
        )
    }
    var scar by remember { mutableStateOf(base.cSectionScarSensitivity) }
    var notes by remember { mutableStateOf(base.notes) }

    val ageValue = age.toIntOrNull()
    val heightValue = height.toIntOrNull()
    val weightValue = weight.replace(',', '.').toDoubleOrNull()
    val valid = name.isNotBlank() && ageValue in 14..100 && heightValue in 120..230 &&
        weightValue != null && weightValue in 30.0..250.0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ScreenGutter)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(if (initial == null) "Novo perfil" else "Editar perfil", style = MaterialTheme.typography.headlineSmall)

        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(60) },
            label = { Text("Nome") },
            singleLine = true,
            shape = ControlShape,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_name_field")
        )

        FieldLabel("Sexo")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BiologicalSex.entries.forEach { option ->
                ChoicePill(
                    label = option.labelPt,
                    selected = sex == option,
                    onClick = {
                        sex = option
                        if (option == BiologicalSex.MALE) postpartum = false
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_sex_${option.name.lowercase()}")
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField("Idade", age, { age = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f).testTag("profile_age_field"))
            NumberField("Altura (cm)", height, { height = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f).testTag("profile_height_field"))
            NumberField(
                "Peso (kg)",
                weight,
                { weight = it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(5) },
                Modifier.weight(1f).testTag("profile_weight_field"),
                decimal = true
            )
        }

        FieldLabel("Nível")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FitnessLevel.entries.forEach { option ->
                ChoicePill(
                    label = option.labelPt,
                    selected = level == option,
                    onClick = { level = option },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        FieldLabel("Objetivo")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrainingGoal.entries.forEach { option ->
                ChoicePill(label = option.labelPt, selected = goal == option, onClick = { goal = option })
            }
        }

        if (sex == BiologicalSex.FEMALE) {
            Panel(color = if (postpartum) AmberSoftContainer else MaterialTheme.colorScheme.surface) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Proteção pós-parto", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Tira dos treinos o que aumenta a pressão na barriga.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = postpartum,
                        onCheckedChange = { postpartum = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = ClinicalSage),
                        modifier = Modifier.testTag("postpartum_switch")
                    )
                }
                if (postpartum) {
                    FieldLabel("Tipo de parto")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(DeliveryType.CESAREAN, DeliveryType.VAGINAL).forEach { option ->
                            ChoicePill(
                                label = option.labelPt,
                                selected = delivery == option,
                                onClick = { delivery = option },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Stepper(
                        value = "$months",
                        unit = if (months == 1) "mês desde o parto" else "meses desde o parto",
                        onMinus = { months = (months - 1).coerceAtLeast(1) },
                        onPlus = { months = (months + 1).coerceAtMost(60) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    FieldLabel("Nível de proteção")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            DiastasisProtectionLevel.PREVENTIVE,
                            DiastasisProtectionLevel.ACTIVE_RECOVERY,
                            DiastasisProtectionLevel.STRICT_PROTECTIVE
                        ).forEach { option ->
                            ChoicePill(
                                label = option.labelPt,
                                detail = option.summaryPt,
                                selected = protection == option,
                                onClick = { protection = option },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (delivery == DeliveryType.CESAREAN) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "A cicatriz ainda está sensível",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = scar,
                                onCheckedChange = { scar = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = ClinicalSage)
                            )
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it.take(300) },
            label = { Text("Observações (opcional)") },
            placeholder = { Text("Ex.: dor leve no joelho direito") },
            shape = ControlShape,
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuietButton(
                text = "Cancelar",
                onClick = onCancel,
                modifier = Modifier
                    .weight(0.8f)
                    .height(58.dp)
            )
            PrimaryButton(
                text = "Salvar",
                icon = Icons.Rounded.Check,
                enabled = valid,
                onClick = {
                    val female = sex == BiologicalSex.FEMALE
                    val protect = female && postpartum
                    onSave(
                        base.copy(
                            name = name.trim(),
                            sex = sex.name,
                            age = ageValue ?: base.age,
                            heightCm = heightValue ?: base.heightCm,
                            weightKg = weightValue ?: base.weightKg,
                            fitnessLevel = level.name,
                            goal = goal.name,
                            postpartumFilterEnabled = protect,
                            deliveryType = if (protect) delivery.name else DeliveryType.NONE.name,
                            monthsPostpartum = if (protect) months else 0,
                            diastasisProtectionLevel = if (protect) protection.name else DiastasisProtectionLevel.NONE.name,
                            cSectionScarSensitivity = protect && delivery == DeliveryType.CESAREAN && scar,
                            notes = notes.trim()
                        )
                    )
                },
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("save_profile_button")
            )
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    decimal: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        shape = ControlShape,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier
    )
}
