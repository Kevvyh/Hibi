package com.kevvyh.hibi

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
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
import androidx.compose.runtime.mutableStateOf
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
import com.kevvyh.hibi.data.backup.BackupManager
import com.kevvyh.hibi.data.backup.DataWiper
import com.kevvyh.hibi.data.checkin.CheckInRepository
import com.kevvyh.hibi.data.checkin.CheckInRules
import com.kevvyh.hibi.data.checkin.CheckInSlot
import com.kevvyh.hibi.data.checkin.CheckInViewModel
import com.kevvyh.hibi.data.settings.HibiSettings
import com.kevvyh.hibi.notifications.Notifications
import com.kevvyh.hibi.security.AppLock
import com.kevvyh.hibi.security.Authenticator
import com.kevvyh.hibi.security.DatabaseUnavailableException
import com.kevvyh.hibi.ui.checkin.CheckInDialog
import com.kevvyh.hibi.ui.security.DatabaseErrorScreen
import com.kevvyh.hibi.ui.security.LockScreen
import com.kevvyh.hibi.ui.settings.SettingsScreen
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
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
class MainActivity : FragmentActivity() {
    private lateinit var universityViewModel: UniversityViewModel
    private lateinit var organizationViewModel: OrganizationViewModel
    private lateinit var financeViewModel: FinanceViewModel
    private lateinit var physicalViewModel: PhysicalViewModel
    private lateinit var checkInViewModel: CheckInViewModel
    private lateinit var settings: HibiSettings

    private var appLock: AppLock? = null
    private var lockMessage by mutableStateOf<String?>(null)
    private var checkInRequest by mutableStateOf<Pair<Long, CheckInSlot>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = HibiSettings.get(applicationContext)

        val database = try {
            HibiDatabase.getInstance(applicationContext)
        } catch (e: DatabaseUnavailableException) {
            setContent {
                HibiTheme {
                    DatabaseErrorScreen(
                        message = e.message.orEmpty(), keyLost = e.keyLost,
                        onRetry = { recreate() },
                        onReset = { DataWiper.resetUnrecoverable(applicationContext); recreate() }
                    )
                }
            }
            return
        }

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
        checkInViewModel = ViewModelProvider(
            this,
            CheckInViewModel.Factory(CheckInRepository(database))
        )[CheckInViewModel::class.java]

        val lock = AppLock(settings)
        appLock = lock
        val backup = BackupManager(applicationContext, database)
        handleIntent(intent)

        setContent {
            HibiTheme {
                val s by settings.state.collectAsState()
                LaunchedEffect(s.secureWindow) {
                    if (s.secureWindow) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                if (s.lockEnabled && lock.locked) {
                    // Mientras está bloqueada no se compone ningún módulo: ningún dato llega a la pantalla.
                    LockScreen(
                        available = Authenticator.isAvailable(this@MainActivity),
                        message = lockMessage,
                        onUnlock = ::promptUnlock,
                        onDisableLock = { settings.setLockEnabled(false); lock.unlock() }
                    )
                    LaunchedEffect(Unit) { promptUnlock() }
                } else {
                    HibiApp(
                        universityViewModel, organizationViewModel, financeViewModel, physicalViewModel, checkInViewModel,
                        settings, backup,
                        checkInRequest = checkInRequest, onCheckInRequestHandled = { checkInRequest = null },
                        authAvailable = { Authenticator.isAvailable(this@MainActivity) },
                        authenticate = { title, onSuccess ->
                            Authenticator.prompt(this@MainActivity, title, "Confirma que eres tú", onSuccess) { }
                        },
                        beforeExternalUi = { lock.skipNextLock() }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        appLock?.onStart()
    }

    override fun onStop() {
        super.onStop()
        appLock?.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun promptUnlock() {
        lockMessage = null
        Authenticator.prompt(this, "Desbloquear Hibi", "Confirma que eres tú", onSuccess = { appLock?.unlock() }, onError = { lockMessage = it })
    }

    /** Abre el registro diario desde el botón "Sí" de la notificación. Los extras vienen de fuera: se validan. */
    private fun handleIntent(intent: Intent?) {
        val received = intent ?: return
        if (received.action != ACTION_CHECK_IN) return
        val slot = CheckInRules.slotFromKey(received.getStringExtra(EXTRA_CHECKIN_SLOT)) ?: return
        val day = received.getLongExtra(EXTRA_CHECKIN_DAY, Long.MIN_VALUE)
        if (!CheckInRules.isPlausibleDay(day, LocalDate.now())) return
        checkInRequest = day to slot
        received.action = null // consumido: no se reabre al rotar la pantalla
    }

    companion object {
        const val ACTION_CHECK_IN = "com.kevvyh.hibi.CHECK_IN"
        const val EXTRA_CHECKIN_SLOT = "check_in_slot"
        const val EXTRA_CHECKIN_DAY = "check_in_day"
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
private fun HibiApp(
    universityViewModel: UniversityViewModel,
    organizationViewModel: OrganizationViewModel,
    financeViewModel: FinanceViewModel,
    physicalViewModel: PhysicalViewModel,
    checkInViewModel: CheckInViewModel,
    settings: HibiSettings,
    backup: BackupManager,
    checkInRequest: Pair<Long, CheckInSlot>?,
    onCheckInRequestHandled: () -> Unit,
    authAvailable: () -> Boolean,
    authenticate: (String, () -> Unit) -> Unit,
    beforeExternalUi: () -> Unit
) {
    var selectedIndex by rememberSaveable { mutableIntStateOf(2) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var checkInTarget by remember { mutableStateOf<Pair<Long, CheckInSlot>?>(null) }
    val blurRadius = remember { Animatable(0f) }
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val settingsState by settings.state.collectAsState()
    val checkIns by checkInViewModel.checkIns.collectAsState()
    val wallets by financeViewModel.wallets.collectAsState()

    // Se pide el permiso de notificaciones una sola vez; después se gestiona desde Ajustes.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && !Notifications.canPost(context) && !settings.notificationPrompted()) {
            settings.markNotificationPrompted()
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(checkInRequest) {
        if (checkInRequest != null) {
            checkInTarget = checkInRequest
            showSettings = false
            onCheckInRequestHandled()
        }
    }

    LaunchedEffect(selectedIndex) {
        blurRadius.snapTo(4f)
        blurRadius.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing)
        )
    }

    if (showSettings) {
        SettingsScreen(settings, backup, authAvailable, authenticate, beforeExternalUi, onBack = { showSettings = false })
    } else {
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
                        2 -> TodayDashboardScreen(
                            contentPadding, universityViewModel, organizationViewModel, financeViewModel, physicalViewModel,
                            checkInViewModel, { showSettings = true }, { day, slot -> checkInTarget = day to slot }
                        ) { selectedIndex = it }
                        3 -> OrganizationScreen(organizationViewModel, contentPadding)
                        else -> PhysicalProgressScreen(physicalViewModel, contentPadding)
                    }
                }
            }
        }
    }

    checkInTarget?.let { target ->
        val epochDay = target.first
        val slot = target.second
        CheckInDialog(
            day = LocalDate.ofEpochDay(epochDay),
            slot = slot,
            existing = checkIns.firstOrNull { it.dateEpochDay == epochDay && it.slot == slot.key },
            wallets = wallets,
            onDismiss = { checkInTarget = null },
            onNo = { checkInViewModel.answerNo(epochDay, slot) },
            onNote = { checkInViewModel.answerYesNote(epochDay, slot, it) },
            onExpense = { name, amount, walletId -> checkInViewModel.answerYesExpense(epochDay, slot, name, amount, walletId) },
            onActivity = { checkInViewModel.answerYesActivity(epochDay, slot, it) }
        )
    }
}
