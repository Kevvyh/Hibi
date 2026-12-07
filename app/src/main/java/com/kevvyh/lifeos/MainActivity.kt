package com.kevvyh.lifeos

import android.os.Bundle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kevvyh.lifeos.ui.theme.LifeOsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LifeOsTheme {
                LifeOsApp()
            }
        }
    }
}

private data class Destination(
    val label: String,
    val icon: ImageVector
)

private val destinations = listOf(
    Destination("Hoy", Icons.Outlined.Home),
    Destination("Uni", Icons.Outlined.School),
    Destination("Dinero", Icons.Outlined.AccountBalanceWallet),
    Destination("Organizar", Icons.Outlined.CalendarMonth),
    Destination("Físico", Icons.Outlined.FitnessCenter)
)

@Composable
private fun LifeOsApp() {
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                destinations.forEachIndexed { index, destination ->
                    NavigationBarItem(
                        selected = selectedIndex == index,
                        onClick = { selectedIndex = index },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { contentPadding ->
        when (selectedIndex) {
            0 -> TodayScreen(contentPadding)
            1 -> ModuleScreen(contentPadding, "Universidad", "Asignaturas, evaluaciones y notas.")
            2 -> ModuleScreen(contentPadding, "Finanzas", "Ingresos, gastos, presupuestos y objetivos.")
            3 -> ModuleScreen(contentPadding, "Organización", "Tareas, calendario y recordatorios.")
            else -> ModuleScreen(contentPadding, "Progreso físico", "Rutinas, sesiones y medidas.")
        }
    }
}

@Composable
private fun TodayScreen(contentPadding: PaddingValues) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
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
                title = "Universidad",
                value = "Sin asignaturas todavía",
                detail = "Agrega tus ramos y sus condiciones de evaluación."
            )
        }
        item {
            SummaryCard(
                title = "Finanzas",
                value = "Tu saldo comienza aquí",
                detail = "Registra movimientos y objetivos de compra."
            )
        }
        item {
            SummaryCard(
                title = "Organización",
                value = "Un día a la vez",
                detail = "Tus tareas y próximos eventos aparecerán aquí."
            )
        }
        item {
            SummaryCard(
                title = "Progreso físico",
                value = "Tu constancia, paso a paso",
                detail = "Programa una rutina y registra cada sesión."
            )
        }
        item {
            Text(
                text = "Los avisos diarios de las 12:00, 16:00 y 22:00 aparecerán aquí cuando estén activos.",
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
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 22.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Medium)
        Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Preparando este espacio", fontWeight = FontWeight.SemiBold)
                Text(
                    "La estructura está lista. En la siguiente entrega conectaremos este módulo con tus datos locales.",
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
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(18.dp),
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

