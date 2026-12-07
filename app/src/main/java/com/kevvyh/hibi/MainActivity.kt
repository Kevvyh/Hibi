package com.kevvyh.hibi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.kevvyh.hibi.data.HibiDatabase
import com.kevvyh.hibi.data.organization.OrganizationRepository
import com.kevvyh.hibi.data.organization.OrganizationViewModel
import com.kevvyh.hibi.data.university.UniversityRepository
import com.kevvyh.hibi.data.university.UniversityViewModel
import com.kevvyh.hibi.data.finance.FinanceRepository
import com.kevvyh.hibi.data.finance.FinanceViewModel
import com.kevvyh.hibi.data.physical.PhysicalRepository
import com.kevvyh.hibi.data.physical.PhysicalViewModel
import com.kevvyh.hibi.ui.theme.HibiInk
import com.kevvyh.hibi.ui.theme.HibiSky
import com.kevvyh.hibi.ui.theme.HibiTheme
import com.kevvyh.hibi.ui.university.UniversityScreen
import com.kevvyh.hibi.ui.organization.OrganizationScreen
import com.kevvyh.hibi.ui.finance.FinanceScreen
import com.kevvyh.hibi.ui.physical.PhysicalProgressScreen
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
class MainActivity : ComponentActivity() {
    private lateinit var universityViewModel: UniversityViewModel
    private lateinit var organizationViewModel: OrganizationViewModel
    private lateinit var financeViewModel: FinanceViewModel
    private lateinit var physicalViewModel: PhysicalViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = HibiDatabase.getInstance(applicationContext)
        universityViewModel = ViewModelProvider(
            this,
            UniversityViewModel.Factory(UniversityRepository(database.universityDao(), database))
        )[UniversityViewModel::class.java]
        organizationViewModel = ViewModelProvider(
            this,
            OrganizationViewModel.Factory(OrganizationRepository(database.organizationDao()))
        )[OrganizationViewModel::class.java]
        financeViewModel = ViewModelProvider(
            this,
            FinanceViewModel.Factory(FinanceRepository(database.financeDao(), database))
        )[FinanceViewModel::class.java]
        physicalViewModel = ViewModelProvider(
            this,
            PhysicalViewModel.Factory(PhysicalRepository(database.physicalDao(), database))
        )[PhysicalViewModel::class.java]

        setContent {
            HibiTheme {
                HibiApp(universityViewModel, organizationViewModel, financeViewModel, physicalViewModel)
            }
        }
    }
}

private data class Destination(
    val label: String,
    val icon: ImageVector,
    val isToday: Boolean = false
)

private val destinations = listOf(
    Destination("Uni", Icons.Outlined.School),
    Destination("Dinero", Icons.Outlined.AccountBalanceWallet),
    Destination("Hoy", Icons.Outlined.Home, isToday = true),
    Destination("Organizar", Icons.Outlined.CalendarMonth),
    Destination("Físico", Icons.Outlined.FitnessCenter)
)

@Composable
private fun HibiApp(universityViewModel: UniversityViewModel, organizationViewModel: OrganizationViewModel, financeViewModel: FinanceViewModel, physicalViewModel: PhysicalViewModel) {
    var selectedIndex by rememberSaveable { mutableIntStateOf(2) }
    val blurRadius = remember { Animatable(0f) }
    val colors = MaterialTheme.colorScheme
    val subjects by universityViewModel.subjects.collectAsState()

    LaunchedEffect(selectedIndex) {
        blurRadius.snapTo(4f)
        blurRadius.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing)
        )
    }

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            NavigationBar(containerColor = colors.surface) {
                destinations.forEachIndexed { index, destination ->
                    val selected = selectedIndex == index
                    val today = destination.isToday
                    NavigationBarItem(
                        selected = selected,
                        onClick = { if (!selected) selectedIndex = index },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = if (today) HibiInk else colors.onSecondaryContainer,
                            selectedTextColor = if (today) HibiSky else colors.secondary,
                            indicatorColor = if (today) HibiSky else colors.secondaryContainer,
                            unselectedIconColor = if (today) HibiSky else colors.onSurfaceVariant,
                            unselectedTextColor = if (today) HibiSky else colors.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { contentPadding ->
        AnimatedContent(
            targetState = selectedIndex,
            transitionSpec = { fadeIn(tween(210)) togetherWith fadeOut(tween(160)) },
            label = "hibi-tab-transition"
        ) { destinationIndex ->
            Box(Modifier.blur(blurRadius.value.dp)) {
                when (destinationIndex) {
                    0 -> UniversityScreen(universityViewModel, contentPadding)
                    1 -> FinanceScreen(financeViewModel, contentPadding)
                    2 -> TodayScreen(contentPadding, subjects.size)
                    3 -> OrganizationScreen(organizationViewModel, contentPadding)
                    else -> PhysicalProgressScreen(physicalViewModel, contentPadding)
                }
            }
        }
    }
}

@Composable
private fun TodayScreen(contentPadding: PaddingValues, subjectCount: Int) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        contentPadding = PaddingValues(start = 22.dp, top = 28.dp, end = 22.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "${LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE", Locale.forLanguageTag("es-CL"))).uppercase()} · TU ESPACIO",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Text("Hoy, a tu ritmo.", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            Text("Una vista simple de lo que quieres cuidar.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            SummaryCard(
                "Universidad",
                if (subjectCount == 1) "1 asignatura" else if (subjectCount == 0) "Sin asignaturas todavía" else "$subjectCount asignaturas",
                if (subjectCount == 0) "Agrega tus ramos y sus condiciones de evaluación." else "Tus condiciones académicas están guardadas en este dispositivo."
            )
        }
        item { SummaryCard("Finanzas", "Tu saldo comienza aquí", "Registra movimientos y objetivos de compra.") }
        item { SummaryCard("Organización", "Un día a la vez", "Tus tareas y próximos eventos aparecerán aquí.") }
        item { SummaryCard("Progreso físico", "Tu constancia, paso a paso", "Programa una rutina y registra cada sesión.") }
        item {
            Text(
                "Los avisos diarios de las 12:00, 16:00 y 22:00 aparecerán aquí cuando estén activos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )
        }
    }
}

@Composable
private fun ModuleScreen(contentPadding: PaddingValues, title: String, description: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 22.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Medium)
        Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Preparando este espacio", fontWeight = FontWeight.SemiBold)
                Text(
                    "La estructura está lista. En las próximas entregas conectaremos este módulo con tus datos locales.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, value: String, detail: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}



