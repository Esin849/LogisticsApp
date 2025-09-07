package com.example.logisticsapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.foundation.text.KeyboardOptions

// --- Data Models ---
data class User(val username: String, val password: String)
data class Vehicle(
    val id: Int,
    val name: String,
    val capacity: Double,
    var isAssigned: Boolean = false
)
data class Shipment(
    val id: Int,
    val productName: String,
    val weight: Double,
    val origin: String,
    val destination: String,
    var status: String = "Pending",
    var vehicle: Vehicle? = null
)

// --- Repository ---
object Repository {
    val users = mutableListOf<User>()
    val vehicles = mutableStateListOf(
        Vehicle(1, "Truck A", 1000.0),
        Vehicle(2, "Van B", 500.0),
        Vehicle(3, "Bike C", 50.0)
    )
    val shipments = mutableStateListOf<Shipment>()
    var shipmentCounter = 1

    // Auto-assign vehicle to shipment based on weight
    fun assignVehicleToShipment(shipment: Shipment): Boolean {
        val availableVehicles = vehicles.filter { !it.isAssigned && it.capacity >= shipment.weight }
        return if (availableVehicles.isNotEmpty()) {
            val bestVehicle = availableVehicles.minByOrNull { it.capacity }
            bestVehicle?.let {
                it.isAssigned = true
                shipment.vehicle = it
                shipment.status = "Assigned"
                true
            } ?: false
        } else {
            false
        }
    }

    // Release vehicle when shipment is delivered
    fun releaseVehicle(shipment: Shipment) {
        shipment.vehicle?.let { vehicle ->
            vehicle.isAssigned = false
            shipment.status = "Delivered"
        }
    }
}

// --- Main Activity ---
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color(0xFF1565C0),
                secondary = Color(0xFF42A5F5),
                background = Color(0xFFF5F5F5),
                surface = Color.White
            )) {
                LogisticsApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogisticsApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination?.route

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("LogisticsApp", fontWeight = FontWeight.Bold) }
            )
        },
        bottomBar = {
            if (currentDestination in listOf("shipments", "vehicles")) {
                NavigationBar {
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Home, null) },
                        label = { Text("Shipments") },
                        selected = currentDestination == "shipments",
                        onClick = { navController.navigate("shipments") }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.LocalShipping, null) },
                        label = { Text("Vehicles") },
                        selected = currentDestination == "vehicles",
                        onClick = { navController.navigate("vehicles") }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Person, null) },
                        label = { Text("Profile") },
                        selected = currentDestination == "login",
                        onClick = { navController.navigate("login") }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "login",
            modifier = Modifier.padding(padding)
        ) {
            composable("login") { LoginScreen(navController) }
            composable("register") { RegisterScreen(navController) }
            composable("shipments") { ShipmentListScreen(navController) }
            composable("create") { CreateShipmentScreen(navController) }
            composable("vehicles") { VehicleListScreen(navController) }
            composable("shipment_details/{shipmentId}") { backStackEntry ->
                val shipmentId = backStackEntry.arguments?.getString("shipmentId")?.toIntOrNull()
                shipmentId?.let { id ->
                    ShipmentDetailsScreen(navController, id)
                }
            }
        }
    }
}

// --- Reusable Title ---
@Composable
fun ScreenTitle(text: String) {
    Text(
        text = text,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 12.dp)
    )
}

// --- Login Screen ---
@Composable
fun LoginScreen(navController: NavHostController) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ScreenTitle("Login")
        OutlinedTextField(
            value = username,
            onValueChange = {
                username = it
                error = "" // Clear error when user types
            },
            label = { Text("Username") },
            modifier = Modifier.fillMaxWidth(),
            isError = error.isNotEmpty()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                error = "" // Clear error when user types
            },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            isError = error.isNotEmpty()
        )
        Spacer(Modifier.height(16.dp))
        FilledTonalButton(
            onClick = {
                if (username.isBlank() || password.isBlank()) {
                    error = "Please fill in all fields"
                } else {
                    val user = Repository.users.find { it.username == username && it.password == password }
                    if (user != null) {
                        navController.navigate("shipments") {
                            popUpTo("login") { inclusive = true }
                        }
                    } else {
                        error = "Invalid credentials"
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Login")
        }
        TextButton(onClick = { navController.navigate("register") }) {
            Text("Don't have an account? Register")
        }
        if (error.isNotEmpty()) {
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

// --- Register Screen ---
@Composable
fun RegisterScreen(navController: NavHostController) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var success by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ScreenTitle("Register")
        OutlinedTextField(
            value = username,
            onValueChange = {
                username = it
                error = ""
                success = ""
            },
            label = { Text("Username") },
            modifier = Modifier.fillMaxWidth(),
            isError = error.isNotEmpty()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                error = ""
                success = ""
            },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            isError = error.isNotEmpty()
        )
        Spacer(Modifier.height(16.dp))
        FilledTonalButton(
            onClick = {
                when {
                    username.isBlank() || password.isBlank() -> {
                        error = "Please fill in all fields"
                    }
                    Repository.users.any { it.username == username } -> {
                        error = "Username already exists"
                    }
                    password.length < 4 -> {
                        error = "Password must be at least 4 characters"
                    }
                    else -> {
                        Repository.users.add(User(username, password))
                        success = "Registration successful! You can now login."
                        username = ""
                        password = ""
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Register")
        }
        TextButton(onClick = { navController.navigate("login") }) {
            Text("Already have an account? Login")
        }
        if (error.isNotEmpty()) {
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        if (success.isNotEmpty()) {
            Text(
                text = success,
                color = Color(0xFF4CAF50),
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

// --- Shipment List ---
@Composable
fun ShipmentListScreen(navController: NavHostController) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        ScreenTitle("Shipments")

        if (Repository.shipments.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "No shipments yet",
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Create your first shipment below",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(Repository.shipments) { shipment ->
                    ShipmentCard(
                        shipment = shipment,
                        onStatusUpdate = { newStatus ->
                            if (newStatus == "Delivered") {
                                Repository.releaseVehicle(shipment)
                            }
                        },
                        onClick = {
                            navController.navigate("shipment_details/${shipment.id}")
                        }
                    )
                }
            }
        }

        FilledTonalButton(
            onClick = { navController.navigate("create") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("➕ Create Shipment")
        }
    }
}

@Composable
fun ShipmentCard(
    shipment: Shipment,
    onStatusUpdate: (String) -> Unit,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        onClick = onClick
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("📦 ${shipment.productName}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("From: ${shipment.origin} → ${shipment.destination}")
                    Text("Weight: ${shipment.weight} kg")
                    shipment.vehicle?.let { Text("Vehicle: ${it.name}") }
                }

                // Status chip
                val statusColor = when (shipment.status) {
                    "Pending" -> Color(0xFFFF9800)
                    "Assigned" -> Color(0xFF2196F3)
                    "In Transit" -> Color(0xFF9C27B0)
                    "Delivered" -> Color(0xFF4CAF50)
                    else -> Color.Gray
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.1f))
                ) {
                    Text(
                        text = shipment.status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = statusColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Action buttons for status updates
            if (shipment.status != "Delivered") {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (shipment.status) {
                        "Assigned" -> {
                            OutlinedButton(
                                onClick = {
                                    shipment.status = "In Transit"
                                    onStatusUpdate("In Transit")
                                }
                            ) {
                                Text("Start Transit", fontSize = 12.sp)
                            }
                        }
                        "In Transit" -> {
                            OutlinedButton(
                                onClick = {
                                    onStatusUpdate("Delivered")
                                }
                            ) {
                                Text("Mark Delivered", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- Create Shipment ---
@Composable
fun CreateShipmentScreen(navController: NavHostController) {
    var productName by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var origin by remember { mutableStateOf("") }
    var destination by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        ScreenTitle("Create Shipment")

        OutlinedTextField(
            value = productName,
            onValueChange = {
                productName = it
                error = ""
            },
            label = { Text("Product Name") },
            modifier = Modifier.fillMaxWidth(),
            isError = error.contains("product")
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = weight,
            onValueChange = {
                // Only allow numbers and decimal point
                if (it.matches(Regex("^\\d*\\.?\\d*$"))) {
                    weight = it
                    error = ""
                }
            },
            label = { Text("Weight (kg)") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            isError = error.contains("weight")
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = origin,
            onValueChange = {
                origin = it
                error = ""
            },
            label = { Text("Origin") },
            modifier = Modifier.fillMaxWidth(),
            isError = error.contains("origin")
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = destination,
            onValueChange = {
                destination = it
                error = ""
            },
            label = { Text("Destination") },
            modifier = Modifier.fillMaxWidth(),
            isError = error.contains("destination")
        )

        Spacer(Modifier.height(16.dp))

        FilledTonalButton(
            onClick = {
                when {
                    productName.isBlank() -> error = "Product name is required"
                    weight.isBlank() -> error = "Weight is required"
                    weight.toDoubleOrNull() == null -> error = "Invalid weight format"
                    weight.toDoubleOrNull()!! <= 0 -> error = "Weight must be greater than 0"
                    origin.isBlank() -> error = "Origin is required"
                    destination.isBlank() -> error = "Destination is required"
                    origin.equals(destination, ignoreCase = true) -> error = "Origin and destination cannot be the same"
                    else -> {
                        isLoading = true
                        val shipmentWeight = weight.toDouble()
                        val shipment = Shipment(
                            id = Repository.shipmentCounter++,
                            productName = productName.trim(),
                            weight = shipmentWeight,
                            origin = origin.trim(),
                            destination = destination.trim()
                        )

                        // Try to auto-assign vehicle
                        val assigned = Repository.assignVehicleToShipment(shipment)
                        if (!assigned) {
                            shipment.status = "No Vehicle Available"
                        }

                        Repository.shipments.add(shipment)
                        isLoading = false
                        navController.popBackStack()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text("Save Shipment")
        }

        if (error.isNotEmpty()) {
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

// --- Vehicle List ---
@Composable
fun VehicleListScreen(navController: NavHostController) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        ScreenTitle("Available Vehicles")

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(Repository.vehicles) { vehicle ->
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(vehicle.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text("Capacity: ${vehicle.capacity} kg")
                            }

                            // Status indicator
                            val statusColor = if (vehicle.isAssigned) Color(0xFFFF5722) else Color(0xFF4CAF50)
                            val statusText = if (vehicle.isAssigned) "Assigned" else "Available"

                            Card(
                                colors = CardDefaults.cardColors(containerColor = statusColor.copy(alpha = 0.1f))
                            ) {
                                Text(
                                    text = statusText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = statusColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Show which shipment is assigned if any
                        if (vehicle.isAssigned) {
                            val assignedShipment = Repository.shipments.find { it.vehicle?.id == vehicle.id }
                            assignedShipment?.let { shipment ->
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Assigned to: ${shipment.productName}",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- Shipment Details Screen ---
@Composable
fun ShipmentDetailsScreen(navController: NavHostController, shipmentId: Int) {
    val shipment = Repository.shipments.find { it.id == shipmentId }

    if (shipment == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Shipment not found", fontSize = 18.sp)
            TextButton(onClick = { navController.popBackStack() }) {
                Text("Go Back")
            }
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        ScreenTitle("Shipment Details")

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("Product: ${shipment.productName}", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))

                DetailRow("ID", "#${shipment.id}")
                DetailRow("Weight", "${shipment.weight} kg")
                DetailRow("Origin", shipment.origin)
                DetailRow("Destination", shipment.destination)
                DetailRow("Status", shipment.status)
                shipment.vehicle?.let { vehicle ->
                    DetailRow("Assigned Vehicle", "${vehicle.name} (${vehicle.capacity} kg capacity)")
                }

                if (shipment.vehicle == null && shipment.status == "Pending") {
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = {
                            val assigned = Repository.assignVehicleToShipment(shipment)
                            if (!assigned) {
                                shipment.status = "No Vehicle Available"
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Try Assign Vehicle")
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        OutlinedButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Back to Shipments")
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Normal)
    }
}