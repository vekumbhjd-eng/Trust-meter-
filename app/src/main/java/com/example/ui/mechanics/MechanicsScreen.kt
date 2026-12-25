package com.example.ui.mechanics

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.dialPhone
import com.example.core.formatDistance
import com.example.core.haversineKm
import com.example.core.openMapDirections
import com.example.data.IndiaCategories
import com.example.data.Mechanic
import com.example.ui.AiTaskState
import com.example.ui.UiState
import com.example.ui.UserLocation
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.BenefitGreen
import com.example.ui.theme.NumericFontFamily
import com.example.ui.theme.TrustAmberTertiary
import com.example.ui.theme.TrustBluePrimary
import com.example.ui.theme.TrustTealSecondary
import com.google.android.gms.location.LocationServices

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MechanicsScreen(
    mechanicsState: UiState<List<Mechanic>>,
    userLocation: UserLocation?,
    diagnosisState: AiTaskState<String>,
    onLocationUpdated: (Double, Double) -> Unit,
    onAddMechanicClick: () -> Unit,
    onRateMechanic: (String, Int) -> Unit,
    onDiagnoseIssue: (String, String) -> Unit,
    onResetDiagnosis: () -> Unit,
    onLoadStarter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedSpecialty by remember { mutableStateOf("All") }
    var showDiagnosisSheet by remember { mutableStateOf(false) }

    val fusedClient = remember(context) { LocationServices.getFusedLocationProviderClient(context) }

    @SuppressLint("MissingPermission")
    fun fetchLastLocation() {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) return

        fusedClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                onLocationUpdated(loc.latitude, loc.longitude)
            }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            fetchLastLocation()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Location banner + AI Diagnostic CTA
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = TrustBluePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (userLocation != null)
                            "Nearby GPS active (${String.format("%.3f, %.3f", userLocation.latitude, userLocation.longitude)})"
                        else
                            "Enable GPS to sort mechanics by distance",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) fetchLastLocation()
                            else locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("enable_gps_button")
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (userLocation != null) "Refresh GPS" else "Find Near Me", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            onResetDiagnosis()
                            showDiagnosisSheet = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("ai_diagnose_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("AI Fault Check", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Specialty filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IndiaCategories.mechanicSpecialties.forEach { spec ->
                FilterChip(
                    selected = selectedSpecialty == spec,
                    onClick = { selectedSpecialty = spec },
                    label = { Text(spec, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        when (mechanicsState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = mechanicsState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            is UiState.Success -> {
                val sorted = remember(mechanicsState.data, selectedSpecialty, userLocation) {
                    mechanicsState.data
                        .filter { selectedSpecialty == "All" || it.specialty.equals(selectedSpecialty, ignoreCase = true) }
                        .map { mech ->
                            val dist = userLocation?.let {
                                haversineKm(it.latitude, it.longitude, mech.latitude, mech.longitude)
                            }
                            mech to dist
                        }
                        .sortedBy { it.second ?: Double.MAX_VALUE }
                }

                if (sorted.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Build,
                        title = "Nearby Mechanics Add Karo",
                        subtitle = "Apne area ke trusted bike, car, AC, mobile ya inverter mechanics ko GPS location aur phone number ke saath jodo.",
                        primaryButtonText = "+ Add Nearby Mechanic",
                        onPrimaryClick = onAddMechanicClick,
                        secondaryButtonText = if (mechanicsState.data.isEmpty()) "Add Sample Mechanic" else null,
                        onSecondaryClick = if (mechanicsState.data.isEmpty()) onLoadStarter else null
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(sorted, key = { it.first.id }) { (mechanic, distKm) ->
                            MechanicCard(
                                mechanic = mechanic,
                                distanceKm = distKm,
                                onCall = { dialPhone(context, mechanic.phone) },
                                onDirections = {
                                    openMapDirections(context, mechanic.latitude, mechanic.longitude, mechanic.shopName)
                                },
                                onRate = { stars -> onRateMechanic(mechanic.id, stars) }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    if (showDiagnosisSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDiagnosisSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            AiMechanicDiagnosisSheet(
                diagnosisState = diagnosisState,
                onDiagnose = onDiagnoseIssue
            )
        }
    }
}

@Composable
private fun MechanicCard(
    mechanic: Mechanic,
    distanceKm: Double?,
    onCall: () -> Unit,
    onDirections: () -> Unit,
    onRate: (Int) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(TrustTealSecondary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Build, contentDescription = null, tint = TrustTealSecondary)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(mechanic.shopName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${mechanic.specialty} • ${mechanic.ownerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TrustBluePrimary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (distanceKm != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = formatDistance(distanceKm),
                                fontFamily = NumericFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = TrustAmberTertiary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (mechanic.ratingCount > 0)
                                String.format("%.1f (%d)", mechanic.averageRating, mechanic.ratingCount)
                            else "New",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    "${mechanic.address}, ${mechanic.city}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    "${mechanic.openHours} • ${mechanic.phone}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (mechanic.services.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    mechanic.services.forEach { srv ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = srv,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onCall,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BenefitGreen, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mechanic_call_button")
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = stringResource(R.string.cd_call_mechanic), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Call")
                }
                OutlinedButton(
                    onClick = onDirections,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mechanic_directions_button")
                ) {
                    Icon(Icons.Rounded.Navigation, contentDescription = stringResource(R.string.cd_directions), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Location")
                }
                OutlinedButton(
                    onClick = { onRate(5) },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Rounded.Star, contentDescription = "Rate 5 stars", tint = TrustAmberTertiary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun AiMechanicDiagnosisSheet(
    diagnosisState: AiTaskState<String>,
    onDiagnose: (String, String) -> Unit
) {
    var category by remember { mutableStateOf("Bike & Scooter") }
    var issue by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TrustBluePrimary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("AI Pre-Mechanic Check", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            "Mechanic ko call karne se pehle fault aur ₹ estimate jaan lo.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IndiaCategories.mechanicSpecialties.drop(1).forEach { spec ->
                FilterChip(
                    selected = category == spec,
                    onClick = { category = spec },
                    label = { Text(spec) }
                )
            }
        }
        OutlinedTextField(
            value = issue,
            onValueChange = { issue = it },
            label = { Text("Problem likhein (e.g. Bike kick start nahi ho rahi, white smoke aa raha)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { onDiagnose(category, issue) },
            enabled = issue.isNotBlank() && diagnosisState !is AiTaskState.Loading,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Check Fault & Repair Cost")
        }

        when (diagnosisState) {
            AiTaskState.Loading -> {
                Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Checking fault...")
                }
            }

            is AiTaskState.Streaming -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(diagnosisState.text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(14.dp))
                }
            }

            is AiTaskState.Success -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(diagnosisState.data, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(14.dp))
                }
            }

            is AiTaskState.Error -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        diagnosisState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            AiTaskState.Idle -> Unit
        }
    }
}
