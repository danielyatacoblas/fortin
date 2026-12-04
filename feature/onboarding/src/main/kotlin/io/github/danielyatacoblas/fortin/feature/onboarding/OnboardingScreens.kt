package io.github.danielyatacoblas.fortin.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.danielyatacoblas.fortin.core.designsystem.component.FortinCard
import io.github.danielyatacoblas.fortin.core.designsystem.component.FortinPrimaryButton
import io.github.danielyatacoblas.fortin.core.designsystem.component.FortinSecondaryButton
import io.github.danielyatacoblas.fortin.core.designsystem.component.Illustration
import io.github.danielyatacoblas.fortin.core.designsystem.component.MeshGradientCard
import io.github.danielyatacoblas.fortin.core.designsystem.component.OnboardingIllustration
import io.github.danielyatacoblas.fortin.core.designsystem.component.SecurityLevelBadge
import io.github.danielyatacoblas.fortin.core.designsystem.theme.FortinTheme
import kotlinx.coroutines.launch

private data class IntroPage(val illustration: Illustration, val kicker: String, val title: String, val body: String)

private val pages = listOf(
    IntroPage(
        Illustration.CHIP,
        "TU LLAVE, EN EL CHIP",
        "Tus gastos, cifrados por el chip seguro de tu teléfono",
        "La llave que abre tu bóveda nace dentro de StrongBox o del TEE y nunca puede salir de ahí. " +
            "Ni siquiera Fortín puede copiarla.",
    ),
    IntroPage(
        Illustration.NO_CLOUD,
        "SIN NUBE",
        "Nada sale de tu teléfono",
        "Fortín no tiene permiso de internet: no hay cuentas, servidores ni anuncios. " +
            "Ideal si eres freelancer y no quieres entregar tus finanzas a nadie.",
    ),
    IntroPage(
        Illustration.ON_DEVICE_AI,
        "IA EN EL EQUIPO",
        "Categorías y resúmenes con Gemini Nano",
        "Si tu teléfono tiene Gemini Nano, ordena tus gastos sin conexión. Si no, un motor de reglas " +
            "lo hace igual de rápido. Tú decides y aprende de ti.",
    ),
)

@Composable
fun OnboardingRoute(onFinished: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    OnboardingScreen(state, viewModel::onIntent, onFinished)
}

@Composable
fun OnboardingScreen(state: OnboardingUiState, onIntent: (OnboardingIntent) -> Unit, onFinished: () -> Unit) {
    Box(Modifier.fillMaxSize().background(FortinTheme.colors.canvas).statusBarsPadding().navigationBarsPadding()) {
        AnimatedContent(
            targetState = state.step is OnboardingStep.RecoveryCode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "onboarding",
        ) { showCode ->
            val step = state.step
            if (showCode && step is OnboardingStep.RecoveryCode) {
                RecoveryCodeStep(step, onIntent, onFinished)
            } else {
                IntroPager(state, onIntent)
            }
        }
    }
}

@Composable
private fun IntroPager(state: OnboardingUiState, onIntent: (OnboardingIntent) -> Unit) {
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == pages.lastIndex
    val creating = state.step == OnboardingStep.Creating
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Fortín", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (!last) {
                TextButton(
                    onClick = { scope.launch { pager.animateScrollToPage(pages.lastIndex) } },
                ) { Text("Saltar") }
            }
        }
        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { index ->
            val page = pages[index]
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                OnboardingIllustration(page.illustration, size = 260.dp)
                Spacer(Modifier.height(28.dp))
                Text(
                    page.kicker,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(8.dp))
                Text(page.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(
                    page.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = FortinTheme.colors.inkSoft,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalArrangement = Arrangement.Center) {
            repeat(pages.size) { i -> PagerDot(selected = i == pager.currentPage) }
        }
        state.error?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        FortinPrimaryButton(
            text = if (last) "Crear mi bóveda" else "Siguiente",
            icon = if (last) Icons.Outlined.Fingerprint else null,
            loading = creating,
            onClick = {
                if (last) {
                    onIntent(
                        OnboardingIntent.CreateVault,
                    )
                } else {
                    scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                }
            },
        )
        Spacer(Modifier.height(10.dp))
        FortinSecondaryButton(
            text = "Probar con datos de ejemplo",
            onClick = { onIntent(OnboardingIntent.TryDemo) },
            enabled = !creating,
        )
    }
}

@Composable
private fun PagerDot(selected: Boolean) {
    val width by animateDpAsState(if (selected) 24.dp else 8.dp, label = "dot")
    val color by animateColorAsState(
        if (selected) FortinTheme.colors.ink else FortinTheme.colors.hairline,
        label = "dotColor",
    )
    Box(Modifier.padding(horizontal = 4.dp).height(8.dp).width(width).background(color, RoundedCornerShape(50)))
}

@Composable
private fun RecoveryCodeStep(
    step: OnboardingStep.RecoveryCode,
    onIntent: (OnboardingIntent) -> Unit,
    onFinished: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Bóveda creada", style = MaterialTheme.typography.headlineLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tu llave vive en  ", style = MaterialTheme.typography.bodyLarge)
            SecurityLevelBadge(step.level)
        }
        if (step.strongBoxFallback) {
            Text(
                "Tu teléfono anuncia StrongBox pero no aceptó esta llave; se creó en el TEE.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        MeshGradientCard(Modifier.fillMaxWidth(), animate = false) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "CÓDIGO DE RECUPERACIÓN",
                    style = MaterialTheme.typography.labelMedium,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    step.code,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 21.sp,
                    color = androidx.compose.ui.graphics.Color.White,
                    textAlign = TextAlign.Center,
                )
            }
        }
        FortinCard {
            Text("Por qué importa", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                "Si añades o cambias una huella, Android invalida la llave por seguridad. " +
                    "Este código es la única forma " +
                    "de recuperar tus datos. Anótalo en papel, fuera del teléfono. No lo volveremos a mostrar.",
                style = MaterialTheme.typography.bodyMedium,
                color = FortinTheme.colors.inkSoft,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = step.confirmed,
                    role = Role.Checkbox,
                    onValueChange = { onIntent(OnboardingIntent.ConfirmSaved(it)) },
                ),
        ) {
            Checkbox(checked = step.confirmed, onCheckedChange = null)
            Text("Guardé mi código en un lugar seguro")
        }
        FortinPrimaryButton(text = "Entrar a Fortín", onClick = onFinished, enabled = step.confirmed)
    }
}

@Composable
fun LockRoute(viewModel: LockViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.onIntent(LockIntent.Unlock) }
    LockScreen(state, viewModel::onIntent)
}

@Composable
fun LockScreen(state: LockUiState, onIntent: (LockIntent) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(FortinTheme.colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(32.dp))
        MeshGradientCard(Modifier.size(112.dp), radius = 36.dp) {
            Icon(
                Icons.Outlined.Lock,
                contentDescription = null,
                tint = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.size(44.dp).align(Alignment.Center),
            )
        }
        Text("Fortín está bloqueado", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Tu bóveda se abre con una llave que vive en el hardware del teléfono.",
            style = MaterialTheme.typography.bodyLarge,
            color = FortinTheme.colors.inkSoft,
            textAlign = TextAlign.Center,
        )
        if (state.keyInvalidated) {
            FortinCard(color = MaterialTheme.colorScheme.errorContainer) {
                Text(
                    "Tu biometría cambió. Por seguridad la llave de la bóveda quedó invalidada. " +
                        "Ingresa tu código de recuperación para crear una llave nueva.",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
        if (state.recoveryMode) {
            OutlinedTextField(
                value = state.code,
                onValueChange = { onIntent(LockIntent.CodeChanged(it)) },
                label = { Text("Código de recuperación") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
            )
            FortinPrimaryButton(
                text = "Recuperar mis datos",
                onClick = { onIntent(LockIntent.SubmitRecovery) },
                loading = state.busy,
            )
            if (!state.keyInvalidated) TextButton(onClick = { onIntent(LockIntent.HideRecovery) }) { Text("Volver") }
        } else {
            Spacer(Modifier.height(8.dp))
            FortinPrimaryButton(
                text = "Desbloquear",
                icon = Icons.Outlined.Fingerprint,
                onClick = { onIntent(LockIntent.Unlock) },
                loading = state.busy,
            )
            TextButton(onClick = { onIntent(LockIntent.ShowRecovery) }) { Text("Usar código de recuperación") }
        }
        if (state.busy && state.recoveryMode) CircularProgressIndicator()
        state.message?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
    }
}
