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
import androidx.compose.foundation.clickable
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
import com.kevvyh.hibi.data.organization.OrganizationReminderScheduler
import com.kevvyh.hibi.data.organization.OrganizationViewModel
import com.kevvyh.hibi.data.university.UniversityRepository
import com.kevvyh.hibi.data.university.UniversityViewModel
import com.kevvyh.hibi.data.finance.FinanceRepository
import com.kevvyh.hibi.data.finance.FinanceViewModel
import com.kevvyh.hibi.data.finance.FinancialMovementEntity
import com.kevvyh.hibi.data.finance.SavingsGoalEntity
import com.kevvyh.hibi.data.finance.GoalContributionEntity
import com.kevvyh.hibi.data.finance.FinancialTransferEntity
import com.kevvyh.hibi.data.organization.TaskEntity
import com.kevvyh.hibi.data.organization.TaskOccurrenceEntity
import com.kevvyh.hibi.data.organization.EventEntity
import com.kevvyh.hibi.data.physical.PhysicalViewModel
import com.kevvyh.hibi.data.physical.WorkoutRoutineEntity
import com.kevvyh.hibi.data.physical.WorkoutSessionEntity
import com.kevvyh.hibi.data.university.AssessmentComponent
import com.kevvyh.hibi.data.university.SubjectEntity
import com.kevvyh.hibi.data.physical.PhysicalRepository
import com.kevvyh.hibi.ui.theme.HibiInk
import com.kevvyh.hibi.ui.theme.HibiSky
import com.kevvyh.hibi.ui.theme.HibiTheme
import com.kevvyh.hibi.ui.university.UniversityScreen
import com.kevvyh.hibi.ui.organization.OrganizationScreen
import com.kevvyh.hibi.ui.finance.FinanceScreen
import com.kevvyh.hibi.ui.physical.PhysicalProgressScreen
import com.kevvyh.hibi.ui.today.TodayDashboardScreen
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.text.NumberFormat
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
            OrganizationViewModel.Factory(OrganizationRepository(database.organizationDao(), database), OrganizationReminderScheduler(applicationContext))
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
                    2 -> TodayDashboardScreen(contentPadding, universityViewModel, organizationViewModel, financeViewModel, physicalViewModel) { selectedIndex = it }
                    3 -> OrganizationScreen(organizationViewModel, contentPadding)
                    else -> PhysicalProgressScreen(physicalViewModel, contentPadding)
                }
            }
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


