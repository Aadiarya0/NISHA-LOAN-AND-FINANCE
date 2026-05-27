package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.EmiViewModel
import com.example.ui.LanguageHelper
import com.example.ui.LanguageHelper.Language
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val viewModel: EmiViewModel = viewModel()
                MainAppScreen(viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(viewModel: EmiViewModel) {
    val context = LocalContext.current
    val currentLang by viewModel.currentLanguage.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val scope = rememberCoroutineScope()

    // Multi-Language wrapper translate helper
    fun t(key: String): String {
        return LanguageHelper.translate(key, currentLang)
    }

    var selectedSection by remember { mutableStateOf("landing") }

    // Navigation & Security Safeguards
    val userRole = currentUser?.role ?: "Guest"

    // Session Timer Countdown
    val timeoutSetting by viewModel.sessionTimeoutMinutes.collectAsState()
    var sessionTimeLeftSeconds by remember { mutableStateOf(timeoutSetting * 60) }

    LaunchedEffect(currentUser, timeoutSetting) {
        if (currentUser != null) {
            sessionTimeLeftSeconds = timeoutSetting * 60
            while (sessionTimeLeftSeconds > 0) {
                kotlinx.coroutines.delay(1000)
                sessionTimeLeftSeconds--
            }
            // Security timeout simulation
            viewModel.logout()
            selectedSection = "landing"
            Toast.makeText(context, "🔐 Security Timeout: Session expired due to inactivity.", Toast.LENGTH_LONG).show()
        }
    }

    // Explicit Route Guard: Checks permission of active section against user's role
    val isAllowedSection = remember(selectedSection, userRole) {
        when (selectedSection) {
            "admin" -> userRole == "Admin" || userRole == "Super Admin"
            "agent" -> userRole == "Agent" || userRole == "Super Admin"
            "eligibility" -> userRole == "User" || userRole == "Admin" || userRole == "Super Admin"
            "dashboard" -> userRole == "User" || userRole == "Admin" || userRole == "Super Admin"
            else -> true // landing, calculator, chat always allowed
        }
    }

    // If the user's role is restricted, force redirect or override view with alert
    if (currentUser == null) {
        // Render secure glassmorphic authentication screen
        AuthScreen(viewModel)
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = t("app_title").uppercase(),
                                letterSpacing = 2.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "Hello, ${currentUser?.fullName?.substringBefore(" ") ?: "Rajesh"}",
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    },
                    actions = {
                        // Ticking session clock
                        Row(
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(0.4f), RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.surfaceVariant.copy(0.6f), RoundedCornerShape(12.dp))
                                .clickable {
                                    sessionTimeLeftSeconds = timeoutSetting * 60
                                    Toast.makeText(context, "Session extended successfully!", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.LockClock, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            val mins = sessionTimeLeftSeconds / 60
                            val secs = sessionTimeLeftSeconds % 60
                            Text(
                                text = String.format("%02d:%02d", mins, secs),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (sessionTimeLeftSeconds < 60) Color.Red else MaterialTheme.colorScheme.primary
                            )
                        }

                        // Language Switcher dropdown
                        var showLangMenu by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(0.4f), CircleShape)
                                .border(1.dp, MaterialTheme.colorScheme.surfaceVariant.copy(0.6f), CircleShape)
                                .clickable { showLangMenu = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (currentLang == Language.ENGLISH) "EN" else if (currentLang == Language.HINDI) "HI" else "HN",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Icon(
                                Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showLangMenu,
                            onDismissRequest = { showLangMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("English") },
                                onClick = {
                                    viewModel.setLanguage(Language.ENGLISH)
                                    showLangMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Hinglish (Hing)") },
                                onClick = {
                                    viewModel.setLanguage(Language.HINGLISH)
                                    showLangMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("हिंदी (Hindi)") },
                                onClick = {
                                    viewModel.setLanguage(Language.HINDI)
                                    showLangMenu = false
                                }
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        // Log Out / Security Account Info Trigger
                        var showProfileMenu by remember { mutableStateOf(false) }
                        val initials = currentUser?.fullName?.split(" ")?.mapNotNull { it.firstOrNull() }?.joinToString("")?.take(2)?.uppercase() ?: "RK"
                        Box(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(38.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(0.2f), CircleShape)
                                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(0.4f), CircleShape)
                                .clickable { showProfileMenu = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        DropdownMenu(
                            expanded = showProfileMenu,
                            onDismissRequest = { showProfileMenu = false }
                        ) {
                            Column(modifier = Modifier.padding(12.dp).width(180.dp)) {
                                Text(currentUser?.fullName ?: "User", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Role: ${currentUser?.role}", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Divider()
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            DropdownMenuItem(
                                text = { Text("🔐 Logout Session", color = Color.Red) },
                                onClick = {
                                    showProfileMenu = false
                                    viewModel.logout()
                                    selectedSection = "landing"
                                    Toast.makeText(context, "Logged out successfully.", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                // Role-restricted Bottom Navigation items setup
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = selectedSection == "landing",
                        onClick = { selectedSection = "landing" },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text(t("landing"), fontSize = 10.sp, maxLines = 1) }
                    )

                    // Customers only dashboard view or admins
                    if (userRole == "User" || userRole == "Admin" || userRole == "Super Admin") {
                        NavigationBarItem(
                            selected = selectedSection == "dashboard",
                            onClick = { selectedSection = "dashboard" },
                            icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                            label = { Text(t("dashboard"), fontSize = 10.sp, maxLines = 1) }
                        )
                    }

                    NavigationBarItem(
                        selected = selectedSection == "calculator",
                        onClick = { selectedSection = "calculator" },
                        icon = { Icon(Icons.Default.Calculate, contentDescription = null) },
                        label = { Text(t("calculator"), fontSize = 10.sp, maxLines = 1) }
                    )
                    NavigationBarItem(
                        selected = selectedSection == "chat",
                        onClick = { selectedSection = "chat" },
                        icon = { Icon(Icons.Default.SmartToy, contentDescription = null) },
                        label = { Text(t("chat"), fontSize = 10.sp, maxLines = 1) }
                    )

                    // Conditional controls based on role
                    if (userRole == "Admin" || userRole == "Super Admin") {
                        NavigationBarItem(
                            selected = selectedSection == "admin",
                            onClick = { selectedSection = "admin" },
                            icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                            label = { Text("Admin", fontSize = 10.sp, maxLines = 1) }
                        )
                    } else if (userRole == "Agent") {
                        NavigationBarItem(
                            selected = selectedSection == "agent",
                            onClick = { selectedSection = "agent" },
                            icon = { Icon(Icons.Default.SupportAgent, contentDescription = null) },
                            label = { Text("Agent Desk", fontSize = 10.sp, maxLines = 1) }
                        )
                    } else if (userRole == "User") {
                        NavigationBarItem(
                            selected = selectedSection == "eligibility",
                            onClick = { selectedSection = "eligibility" },
                            icon = { Icon(Icons.Default.DoneAll, contentDescription = null) },
                            label = { Text("KYC / Limit", fontSize = 10.sp, maxLines = 1) }
                        )
                    }
                }
            },
            floatingActionButton = {
                // Floating WhatsApp support button
                ExtendedFloatingActionButton(
                    onClick = {
                        val url = "https://api.whatsapp.com/send?phone=919876543210&text=Hello%20Nisha%20Enterprises,%20I%20have%20an%20EMI%20query!"
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Directing to Support WhatsApp Helpline: +91 98765-43210", Toast.LENGTH_LONG).show()
                        }
                    },
                    containerColor = Color(0xFF25D366),
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .padding(bottom = 16.dp, end = 8.dp)
                        .testTag("whatsapp_button")
                ) {
                    Icon(Icons.Default.Call, contentDescription = "WhatsApp Chat")
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WhatsApp", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        ) { innerPadding ->
            // Responsive content bounds for tablet/desktop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 760.dp) // Auto centers and constrains width for elegant non-mobile layouts
                        .fillMaxWidth()
                ) {
                    if (!isAllowedSection) {
                        // Route guard screen block prevent leaks
                        PermissionGuardDeniedScreen(userRole, selectedSection) {
                            selectedSection = "landing"
                        }
                    } else {
                        AnimatedContent(
                            targetState = selectedSection,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                            },
                            label = "ScreenTransition"
                        ) { section ->
                            when (section) {
                                "landing" -> LandingPageScreen(viewModel, onNavigateToCalc = { selectedSection = "calculator" })
                                "dashboard" -> UserDashboardScreen(viewModel, onNavigateToSection = { selectedSection = it })
                                "calculator" -> EmiCalculatorScreen(viewModel)
                                "chat" -> AiChatbotScreen(viewModel)
                                "eligibility" -> EligibilityAndKycScreen(viewModel)
                                "admin" -> AdminPanelScreen(viewModel)
                                "agent" -> AgentPanelScreen(viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------ SCREEN INFO: PERMISSION DENIED GUARD VIEW ------
@Composable
fun PermissionGuardDeniedScreen(role: String, attemptedSection: String, onNavigateHome: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.05f)),
            border = BorderStroke(1.5.dp, Color.Red.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.GppBad,
                    contentDescription = "Restricted Access",
                    tint = Color.Red,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "⚠️ RESTRICTED ACCESS PREVENTED",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    color = Color.Red
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Your account profile role [$role] is not authorized to inspect system-critical module \"${attemptedSection.uppercase()}\" of NISHA ENTERPRISES.",
                    textAlign = TextAlign.Center,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onNavigateHome,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Return Safely to Home", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ------ SCREEN INFO: PREMIUM AUTHENTICATION BOARD WITH OTP SIM ----------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(viewModel: EmiViewModel) {
    val context = LocalContext.current
    val currentLang by viewModel.currentLanguage.collectAsState()
    fun t(key: String): String = LanguageHelper.translate(key, currentLang)

    val lastOtpValue by viewModel.lastGeneratedOtp.collectAsState()
    val lastOtpForUser by viewModel.lastGeneratedOtpFor.collectAsState()

    var activeTabIsLogin by remember { mutableStateOf(true) }
    var loginInputId by remember { mutableStateOf("") }
    var otpEnteredInput by remember { mutableStateOf("") }
    var otpRequestedAndSent by remember { mutableStateOf(false) }

    // Signup Input States
    var registerName by remember { mutableStateOf("") }
    var registerEmail by remember { mutableStateOf("") }
    var registerPhone by remember { mutableStateOf("") }
    var registerRoleSelected by remember { mutableStateOf("User") }
    val rolesList = listOf("User", "Agent", "Admin", "Super Admin")
    var expandRoleDropdown by remember { mutableStateOf(false) }

    // Forgot Pin Mode State
    var isForgotPasswordMode by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A)) // High contrast deep slate
            .verticalScroll(scrollState),
        contentAlignment = Alignment.Center
    ) {
        // High luxury cosmic glowing background canvas
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF818CF8).copy(alpha = 0.25f), Color.Transparent),
                    radius = size.width * 0.8f
                ),
                center = androidx.compose.ui.geometry.Offset(size.width * 0.1f, size.height * 0.2f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF34D399).copy(alpha = 0.15f), Color.Transparent),
                    radius = size.width * 0.7f
                ),
                center = androidx.compose.ui.geometry.Offset(size.width * 0.9f, size.height * 0.8f)
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 482.dp)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Enterprise Logo Emblem
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .background(Color(0xFF1E293B), CircleShape)
                    .border(2.dp, Color(0xFFFFD700).copy(0.4f), CircleShape)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = Color(0xFFFFD700), // Gold
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                "NISHA ENTERPRISES".uppercase(),
                letterSpacing = 4.sp,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
            Text(
                "Secure Fintech & Smart EMI System",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Secure simulated live SMS banner indicator (top of card)
            if (lastOtpValue != null && lastOtpForUser != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1B4B)),
                    border = BorderStroke(1.2.dp, Color(0xFF818CF8).copy(0.4f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CellTower, "", tint = Color(0xFF34D399), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "🔒 SECURE SMS GATEWAY (SIMULATION)",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF34D399),
                                letterSpacing = 1.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "OTP sent to ID \"${lastOtpForUser}\" is code [ $lastOtpValue ] for quick access verification. Valid for 5 minutes.",
                            fontSize = 12.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Authentication Main Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    // TAB SWITCHER
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(0.04f), RoundedCornerShape(16.dp))
                            .padding(4.dp)
                    ) {
                        Button(
                            onClick = { 
                                activeTabIsLogin = true 
                                isForgotPasswordMode = false
                                otpRequestedAndSent = false
                                otpEnteredInput = ""
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (activeTabIsLogin && !isForgotPasswordMode) MaterialTheme.colorScheme.primary else Color.Transparent,
                                contentColor = if (activeTabIsLogin && !isForgotPasswordMode) Color.Black else Color.White
                            )
                        ) {
                            Text("SIGN IN", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.sp)
                        }
                        Button(
                            onClick = { 
                                activeTabIsLogin = false 
                                isForgotPasswordMode = false
                                otpRequestedAndSent = false
                                otpEnteredInput = ""
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!activeTabIsLogin && !isForgotPasswordMode) MaterialTheme.colorScheme.primary else Color.Transparent,
                                contentColor = if (!activeTabIsLogin && !isForgotPasswordMode) Color.Black else Color.White
                            )
                        ) {
                            Text("SIGN UP", fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    if (isForgotPasswordMode) {
                        // FORGOT PASSWORD / PIN VERIFICATION SCREEN
                        Text("Reset Access PIN", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Enter your Gmail or phone number to set up a new password with OTP.", fontSize = 11.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = loginInputId,
                            onValueChange = { loginInputId = it },
                            label = { Text("Gmail or Phone #") },
                            leadingIcon = { Icon(Icons.Default.Security, null) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFFFD700),
                                unfocusedBorderColor = Color.White.copy(0.2f),
                                focusedLabelColor = Color(0xFFFFD700)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (otpRequestedAndSent) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = otpEnteredInput,
                                onValueChange = { otpEnteredInput = it },
                                label = { Text("6-Digit Secret OTP") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                leadingIcon = { Icon(Icons.Default.Pin, null) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF34D399)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                if (!otpRequestedAndSent) {
                                    val r = viewModel.requestOtpForLogin(loginInputId)
                                    if (r != null) {
                                        otpRequestedAndSent = true
                                        Toast.makeText(context, "OTP sent successfully!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Account ID not registered yet. Try Sign Up first!", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    val checked = viewModel.resetPasswordWithOtp(loginInputId, otpEnteredInput)
                                    if (checked) {
                                        Toast.makeText(context, "Welcome back! PIN authenticated.", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Incorrect Code entered.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (otpRequestedAndSent) "Confirm Reset & Sign In" else "Generate Security OTP", fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(
                            onClick = { isForgotPasswordMode = false },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Back to Standard Login", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
                        }

                    } else if (activeTabIsLogin) {
                        // LOGIN MODE WITH PHONE OR EMAIL
                        Text("Verify Account", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Use registered email or mobile number linked with standard active loan profile.", fontSize = 11.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = loginInputId,
                            onValueChange = { loginInputId = it },
                            placeholder = { Text("demo@nishaemi.com or +91 98765-43210") },
                            label = { Text("Gmail or Phone number") },
                            leadingIcon = { Icon(Icons.Default.AlternateEmail, null, tint = MaterialTheme.colorScheme.primary) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                focusedLabelColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (otpRequestedAndSent) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = otpEnteredInput,
                                onValueChange = { otpEnteredInput = it },
                                placeholder = { Text("Enter 6-digit OTP code") },
                                label = { Text("One-Time PIN Code") },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Default.PhonelinkLock, null, tint = Color(0xFF34D399)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                if (!otpRequestedAndSent) {
                                    val codegen = viewModel.requestOtpForLogin(loginInputId)
                                    if (codegen != null) {
                                        otpRequestedAndSent = true
                                        Toast.makeText(context, "6-digit OTP Generated in Simulator Banner Above!", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "ID not found! Use register tab or press quick demo login buttons below.", Toast.LENGTH_LONG).show()
                                    }
                                } else {
                                    val fine = viewModel.verifyOtpAndLogin(loginInputId, otpEnteredInput)
                                    if (fine) {
                                        Toast.makeText(context, "Authentication success!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, "Validation failed: Wrong OTP code code.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (otpRequestedAndSent) "Secure Login" else "Get Verification OTP",
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { isForgotPasswordMode = true }) {
                                Text("Forgot Passcode?", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(Color(0xFF34D399), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("SSL Secured", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                            }
                        }

                    } else {
                        // SIGN UP MODE WITH SELECTABLE ROLE SUPPORT (FOR ROBUST DEMO & ENTERPRISE RBAC TESTING)
                        Text("Create Verified Account", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Setup full details below to initialize a client/agent/admin profile in local database.", fontSize = 11.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = registerName,
                            onValueChange = { registerName = it },
                            label = { Text("Full Name") },
                            leadingIcon = { Icon(Icons.Default.Person, null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = registerEmail,
                            onValueChange = { registerEmail = it },
                            placeholder = { Text("e.g. aditya@gmail.com") },
                            label = { Text("Google Gmail Account ID") },
                            leadingIcon = { Icon(Icons.Default.Email, null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = registerPhone,
                            onValueChange = { registerPhone = it },
                            placeholder = { Text("+91 9XXXX-XXXXX") },
                            label = { Text("Registered Mobile #") },
                            leadingIcon = { Icon(Icons.Default.Phone, null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // ROLE PICKER COMPOSE
                        ExposedDropdownMenuBox(
                            expanded = expandRoleDropdown,
                            onExpandedChange = { expandRoleDropdown = !expandRoleDropdown }
                        ) {
                            OutlinedTextField(
                                value = registerRoleSelected,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Assign System Role") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandRoleDropdown) },
                                leadingIcon = { Icon(Icons.Default.AdminPanelSettings, null, tint = Color(0xFFFFD700)) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = expandRoleDropdown,
                                onDismissRequest = { expandRoleDropdown = false }
                            ) {
                                rolesList.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option, fontWeight = FontWeight.Bold) },
                                        onClick = {
                                            registerRoleSelected = option
                                            expandRoleDropdown = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                val good = viewModel.registerNewUser(
                                    fullName = registerName,
                                    email = registerEmail,
                                    phone = registerPhone,
                                    role = registerRoleSelected
                                )
                                if (good) {
                                    Toast.makeText(context, "Sign Up successful! Profile Registered as $registerRoleSelected.", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(context, "Please complete all inputs.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Create Secure Account & Login", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // EXECUTIVE DEMO QUICK-ACCESS SHORTCUTS (MANDATORY IN FINTECH TESTING)
            Text(
                text = "⚡ QUICK DEVELOPER ROLES SELECTOR",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFFD700),
                letterSpacing = 1.5.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Tap a profile below to log in directly bypass OTP and test role-based dashboard visibilities instantly:",
                fontSize = 11.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Grid of direct login bypass tags
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                // Row 1: Users
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                viewModel.loginUser("demo@nishaemi.com")
                                Toast.makeText(context, "Logged in as Customer (Rahul Sharma)", Toast.LENGTH_SHORT).show()
                            },
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(0.04f)),
                        border = BorderStroke(1.dp, Color.White.copy(0.06f))
                    ) {
                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(20.dp).background(Color(0xFF818CF8).copy(0.2f), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Person, null, tint = Color(0xFF818CF8), modifier = Modifier.size(12.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("Customer Detail", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Rahul Sharma", fontSize = 8.sp, color = Color.Gray)
                            }
                        }
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                viewModel.loginUser("agent@nishaemi.com")
                                Toast.makeText(context, "Logged in as Collection Agent (Vikram Singh)", Toast.LENGTH_SHORT).show()
                            },
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(0.04f)),
                        border = BorderStroke(1.dp, Color.White.copy(0.06f))
                    ) {
                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(20.dp).background(Color(0xFF34D399).copy(0.2f), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.SupportAgent, null, tint = Color(0xFF34D399), modifier = Modifier.size(12.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("Collection Agent", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Vikram Singh", fontSize = 8.sp, color = Color.Gray)
                            }
                        }
                    }
                }

                // Row 2: Admins
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                viewModel.loginUser("admin@nishaemi.com")
                                Toast.makeText(context, "Logged in as Business CEO (Nisha Gupta)", Toast.LENGTH_SHORT).show()
                            },
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(0.04f)),
                        border = BorderStroke(1.dp, Color.White.copy(0.06f))
                    ) {
                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(20.dp).background(Color(0xFFFFD700).copy(0.2f), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.AdminPanelSettings, null, tint = Color(0xFFFFD700), modifier = Modifier.size(12.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("Admin Owner", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Nisha Gupta (CEO)", fontSize = 8.sp, color = Color.Gray)
                            }
                        }
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                viewModel.loginUser("super@nishaemi.com")
                                Toast.makeText(context, "Logged in as Super Admin (Aditya Arya)", Toast.LENGTH_SHORT).show()
                            },
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(0.04f)),
                        border = BorderStroke(1.dp, Color.White.copy(0.06f))
                    ) {
                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(20.dp).background(Color(0xFFE94560).copy(0.2f), CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Key, null, tint = Color(0xFFE94560), modifier = Modifier.size(12.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("Super Admin", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Aditya (Chief Tech)", fontSize = 8.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ------ SCREEN 1: LANDING PAGE ------
@Composable
fun LandingPageScreen(viewModel: EmiViewModel, onNavigateToCalc: () -> Unit) {
    val currentLang by viewModel.currentLanguage.collectAsState()
    fun t(key: String): String = LanguageHelper.translate(key, currentLang)

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Fintech Premium Splash Hero
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Text(" TRUSTED BY 50,000+ CUSTOMERS ", fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.padding(4.dp))
                }

                Text(
                    text = "Welcome to ${t("app_title")}",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    lineHeight = 32.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = t("emi_on_electronics"),
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onNavigateToCalc,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(t("calculator"), fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Quick Stats row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LandingStatItem("0% EMI", "Selected electronics", Icons.Default.Done, Modifier.weight(1f))
            LandingStatItem("10 Mins Approval", "Paperless online KYC", Icons.Default.Speed, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Our Services Core
        Text("Our Smart Offerings", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground)
        Text("Get affordable funding for premium consumer durables", fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ServiceCard("Mobile Phones", "iPhone & Galaxy EMIs from ₹1,999/mo", Icons.Default.PhoneAndroid, "From 0% Downpayment")
            ServiceCard("Laptops & Tablets", "High performance dev units & school pads", Icons.Default.Laptop, "Flat 10% Off Fees")
            ServiceCard("Smart Televisions", "QLED home theaters premium screens", Icons.Default.Tv, "Instant Room approval")
        }

        Spacer(modifier = Modifier.height(24.dp))

        // About NISHA ENTERPRISES Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Storefront, "", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("About Nisha Enterprises", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Established with the vision of making technology & lifestyle electronics universally accessible. In partnership with Bajaj Finserv, PhonePe & HDFC, we provide hyper-transparent, lightning-fast digital cash-flow loans so you never have to delay your dreams.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Testimonials Row
        Text("Real Words from Customers", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
                        Text("AS", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Abhishek Singh", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Verified iPhone 15 Pro Customer", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "\"My college laptop was approved in just 10 minutes at Nisha Enterprises! The Hinglish AI chatbot also alerted me 3 days before EMI due so I never bounce! Best services.\"",
                    fontSize = 13.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // FAQs accordion
        Text("Frequently Answered Questions", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(8.dp))
        FaqItem("What documents represent valid KYC?", "You can instantly upload screenshots or PDFs of Aadhaar card, PAN card, and 3-month salary slip. Approval is fully automatic and digital.")
        FaqItem("How is the AI risk engine helpful?", "Our system uses cutting-edge late-payment prediction. It monitors your historical payments to predict risk and alerts you via WhatsApp & SMS 7, 3, and 1 days prior to ensure zero default penalties.")
        FaqItem("Can I pay via GPay/PhonePe?", "Yes, NISHA ENTERPRISES supports direct payments via and redirect to UPI apps, dynamic QR scan codes, and Bajaj Finserv EMI network.")

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun LandingStatItem(num: String, label: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(num, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun ServiceCard(title: String, desc: String, icon: ImageVector, tag: String) {
    Card(
        modifier = Modifier.width(260.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(desc, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(12.dp))
            Box(modifier = Modifier.background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                Text(tag, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FaqItem(q: String, a: String) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(q, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(0.9f))
                Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, "")
            }
            if (expanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(a, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}


// ------ SCREEN 2: USER DASHBOARD ------
@Composable
fun UserDashboardScreen(viewModel: EmiViewModel, onNavigateToSection: (String) -> Unit) {
    val currentLang by viewModel.currentLanguage.collectAsState()
    fun t(key: String): String = LanguageHelper.translate(key, currentLang)

    val context = LocalContext.current
    val activeLoans by viewModel.activeUserLoans.collectAsState()
    val activePayments by viewModel.activeUserPayments.collectAsState()
    val announcements by viewModel.allAnnouncements.collectAsState()

    // Aggregate stats
    val totalLoanAmount = activeLoans.sumOf { it.price - it.downPayment }
    val paidPayments = activePayments.filter { it.status == "Success" }
    val paidEmiAmount = paidPayments.sumOf { it.amount }
    val pendingPayments = activePayments.filter { it.status == "Upcoming" || it.status == "Pending" }
    val pendingAmount = pendingPayments.sumOf { it.amount }
    val overduePayments = activePayments.filter { it.status == "Overdue" || it.status == "Bounce" }
    val overdueAmount = overduePayments.sumOf { it.amount }

    val completionPercentage = if (totalLoanAmount > 0) {
        (paidEmiAmount / (paidEmiAmount + pendingAmount + overdueAmount) * 100).toInt().coerceIn(0, 100)
    } else {
        0
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Fintech glassmorphic total summary card with gradient glow blobs
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            // Draw gradient glow blobs behind
            Canvas(modifier = Modifier.matchParentSize()) {
                // Top-Left Indigo Glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF818CF8).copy(alpha = 0.22f), Color.Transparent),
                        radius = size.width * 0.5f
                    ),
                    center = androidx.compose.ui.geometry.Offset(0f, 0f)
                )
                // Bottom-Right Emerald Glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF34D399).copy(alpha = 0.12f), Color.Transparent),
                        radius = size.width * 0.45f
                    ),
                    center = androidx.compose.ui.geometry.Offset(size.width, size.height * 0.8f)
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.04f)),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                "TOTAL LOAN BALANCE",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "₹${String.format("%,.2f", totalLoanAmount)}",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )
                        }
                        
                        // Status chip top right
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF34D399).copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                                .border(1.dp, Color(0xFF34D399).copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "$completionPercentage% PAID",
                                color = Color(0xFF34D399),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Progress Bar
                    LinearProgressIndicator(
                        progress = { completionPercentage / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = Color(0xFF818CF8), // Indigo
                        trackColor = Color(0xFF1E293B) // Dark track
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Double Grid split cards inside
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Left block: Next EMI due
                        val nextEmiText = if (pendingPayments.isNotEmpty()) {
                            val next = pendingPayments.sortedBy { it.installmentNo }.first()
                            "Due #${next.installmentNo} • ₹${String.format("%.0f", next.amount)}"
                        } else {
                            "None Pending 🎉"
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(16.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                                .padding(12.dp)
                        ) {
                            Text("Next EMI", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(nextEmiText, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        // Right block: Pending Dues count
                        val pendingCountText = if (pendingPayments.isNotEmpty()) {
                            val count = pendingPayments.size
                            if (count == 1) "1 Installment" else "$count Installments"
                        } else {
                            "Null Dues"
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(16.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                                .padding(12.dp)
                        ) {
                            Text("Pending Dues", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                pendingCountText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (pendingPayments.isNotEmpty()) Color(0xFFFBBF24) else Color.White,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quick Actions Grid matching the Immersive UI layout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Action 1: Pay Now
            Card(
                modifier = Modifier
                    .weight(1.0f)
                    .clickable {
                        val firstPayable = pendingPayments.firstOrNull() ?: overduePayments.firstOrNull()
                        if (firstPayable != null) {
                            viewModel.payEmiNow(firstPayable.id, "UPI")
                            Toast.makeText(context, "₹${String.format("%.2f", firstPayable.amount)} paid instantly via quick-action!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "Amazing! No pending dues to pay at NISHA ENTERPRISES.", Toast.LENGTH_SHORT).show()
                        }
                    },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color.White.copy(0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Payment, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "PAY NOW",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }
            }

            // Action 2: Calc
            Card(
                modifier = Modifier
                    .weight(1.0f)
                    .clickable { onNavigateToSection("calculator") },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant.copy(0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Calculate, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "CALC",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }
            }

            // Action 3: Report
            Card(
                modifier = Modifier
                    .weight(1.0f)
                    .clickable { onNavigateToSection("chat") },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant.copy(0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Description, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "REPORT",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Metrics Grid (Paid, Pending, Overdue, Bounce Alert)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            DashboardMetricCard(t("paid_emi"), "₹${String.format("%,.0f", paidEmiAmount)}", Icons.Default.CheckCircle, Color(0xFF2E7D32), Modifier.weight(1f))
            DashboardMetricCard(t("pending_emi"), "₹${String.format("%,.0f", pendingAmount)}", Icons.Default.Schedule, Color(0xFF1976D2), Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            DashboardMetricCard(t("overdue_emi"), "₹${String.format("%,.0f", overdueAmount)}", Icons.Default.Error, Color(0xFFD32F2F), Modifier.weight(1f))
            DashboardMetricCard(t("bounce_emi"), "₹${String.format("%,.0f", overduePayments.size * 250.0)}", Icons.Default.Warning, Color(0xFFED6C02), Modifier.weight(1f))
        }

        // Overdue Alarm Notification System banner
        if (overduePayments.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Dangerous, "", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Late-Payment AI Alert", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 13.sp)
                        Text(t("bounced_msg"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onErrorContainer.copy(0.85f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Document statement actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    Toast.makeText(context, "Success: Premium PDF Loan Statement (Rahul_NISHA450R_statement.pdf) downloaded to system!", Toast.LENGTH_LONG).show()
                },
                modifier = Modifier.weight(1f).testTag("download_statement"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Download, null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Statement PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Button(
                onClick = {
                    Toast.makeText(context, "Success: Premium Loan Closure Certificate (Nisha_Enterprises_NOC.pdf) generated successfully!", Toast.LENGTH_LONG).show()
                },
                modifier = Modifier.weight(1f).testTag("noc_download"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.FactCheck, null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("NOC Certificate", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Announcements feed list
        if (announcements.isNotEmpty()) {
            Text(t("announcements"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(8.dp))
            announcements.forEach { announce ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(0.5f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Campaign, "", tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(announce.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(announce.content, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Active Loans List header matching the Immersive UI look
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ACTIVE LOANS",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                letterSpacing = 1.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "View All",
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable { onNavigateToSection("eligibility") }
            )
        }
        if (activeLoans.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("No active loans! Buy premium smartphones or laptops starting from ₹1,500 monthly.", textAlign = TextAlign.Center)
                }
            }
        } else {
            activeLoans.forEach { loan ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Row {
                                Icon(
                                    imageVector = when (loan.category) {
                                        "Mobile" -> Icons.Default.PhoneAndroid
                                        "Laptop" -> Icons.Default.Laptop
                                        "TV" -> Icons.Default.Tv
                                        else -> Icons.Default.Storefront
                                    },
                                    null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(loan.productName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text("Category: ${loan.category}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                                }
                            }

                            // Custom Status Badge
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = if (loan.status == "Active") Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    loan.status,
                                    fontSize = 11.sp,
                                    color = if (loan.status == "Active") Color(0xFF2E7D32) else Color(0xFFC62828),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.surfaceVariant)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Finance Value", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                                Text("₹${loan.price - loan.downPayment}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Column {
                                Text("Tenure Months", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                                Text("${loan.tenureMonths} Months", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Column {
                                Text("Interest Rate", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                                Text("${loan.interestRate}% P.A.", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }

                        // Render its EMI history table list inside
                        val paymentsForThisLoan = activePayments.filter { it.loanId == loan.id }
                        if (paymentsForThisLoan.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text("EMI Status Timeline", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(4.dp))

                            paymentsForThisLoan.sortedBy { it.installmentNo }.forEach { payment ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(0.3f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("No. ${payment.installmentNo}", fontSize = 11.sp)
                                    Text("₹${String.format("%.2f", payment.amount)}", fontWeight = FontWeight.SemiBold, fontSize = 11.sp)

                                    // Display color coded Status
                                    val statusColor = when (payment.status) {
                                        "Success" -> Color(0xFF2E7D32)  // Green
                                        "Pending" -> Color(0xFFF7C04A)  // Yellow
                                        "Upcoming" -> Color(0xFF1976D2) // Blue
                                        "Overdue", "Bounce" -> Color(0xFFD32F2F) // Red
                                        else -> Color.Gray
                                    }

                                    Box(
                                        modifier = Modifier
                                            .background(statusColor.copy(0.12f), RoundedCornerShape(4.dp))
                                            .border(1.dp, statusColor.copy(0.5f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(payment.status, fontSize = 9.sp, color = statusColor, fontWeight = FontWeight.Bold)
                                    }

                                    // Render Pay button if upcoming or bounced
                                    if (payment.status == "Bounce" || payment.status == "Upcoming" || payment.status == "Pending" || payment.status == "Overdue") {
                                        Button(
                                            onClick = {
                                                viewModel.payEmiNow(payment.id, "UPI")
                                                Toast.makeText(context, "Success: EMI ₹${String.format("%.1f", payment.amount)} Paid via UPI. Dynamic Receipt generated!", Toast.LENGTH_LONG).show()
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(28.dp).testTag("pay_button_${payment.id}"),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                        ) {
                                            Text("Pay Now", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        // Successful receipt download trigger
                                        IconButton(
                                            onClick = {
                                                Toast.makeText(context, "Slip: Receipt TXN-${payment.transactionRef} for Installment #${payment.installmentNo} downloaded!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Download, "", tint = Color(0xFF2E7D32), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // ------ DEVCES & SESSION TIMEOUT SECURITY CARD -------
        val activeDevices by viewModel.activeDevices.collectAsState()
        val timeoutMinutes by viewModel.sessionTimeoutMinutes.collectAsState()

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(0.15f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(0.08f))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Real-Time Security & Sessions",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Configure inactivity locks and inspect active secure connections to your loan account.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Timeout config dropdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Session Timeout lock", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        Text("Auto sign-out on inactivity", fontSize = 10.sp, color = Color.Gray)
                    }
                    
                    var showTimeoutMenu by remember { mutableStateOf(false) }
                    Box {
                        Button(
                            onClick = { showTimeoutMenu = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("$timeoutMinutes Mins", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Icon(Icons.Default.ArrowDropDown, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        DropdownMenu(
                            expanded = showTimeoutMenu,
                            onDismissRequest = { showTimeoutMenu = false }
                        ) {
                            listOf(2, 5, 15, 30, 60).forEach { mins ->
                                DropdownMenuItem(
                                    text = { Text("$mins Minutes") },
                                    onClick = {
                                        viewModel.setSessionTimeout(mins)
                                        showTimeoutMenu = false
                                        Toast.makeText(context, "Session timeout set to $mins mins.", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "AUTHORIZED REGISTERED DEVICES",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Devices List
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    activeDevices.forEach { (device, status) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (device.contains("Mobile")) Icons.Default.Smartphone else Icons.Default.Laptop,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(device, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(status, fontSize = 9.sp, color = if (status.contains("Active")) Color(0xFF34D399) else Color.Gray)
                                }
                            }
                            if (!status.contains("Current")) {
                                TextButton(
                                    onClick = {
                                        Toast.makeText(context, "Secure Token Invoked: Logged out external device.", Toast.LENGTH_SHORT).show()
                                    },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text("Revoke", fontSize = 10.sp, color = Color.Red, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun DashboardMetricCard(title: String, price: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                Icon(icon, "", tint = color, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(price, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = color, maxLines = 1)
        }
    }
}


// ------ SCREEN 3: EMI CALCULATOR WITH GRAPH AND DETAILS ------
@Composable
fun EmiCalculatorScreen(viewModel: EmiViewModel) {
    val currentLang by viewModel.currentLanguage.collectAsState()
    fun t(key: String): String = LanguageHelper.translate(key, currentLang)

    var productPrice by remember { mutableStateOf("100000") }
    var downPayment by remember { mutableStateOf("20000") }
    var interestRate by remember { mutableStateOf("12.0") }
    var tenureMonths by remember { mutableStateOf(12) }
    var processingFee by remember { mutableStateOf("1500") }

    val scrollState = rememberScrollState()

    // Realtime Calculations
    val calcValues = remember(productPrice, downPayment, interestRate, tenureMonths, processingFee) {
        val price = productPrice.toDoubleOrNull() ?: 0.0
        val down = downPayment.toDoubleOrNull() ?: 0.0
        val iRate = interestRate
        val pFee = processingFee.toDoubleOrNull() ?: 0.0

        viewModel.calculateEmi(price, down, iRate, tenureMonths, pFee)
    }

    val monthlyEmi = calcValues["emi"] as? Double ?: 0.0
    val totalInterest = calcValues["interest"] as? Double ?: 0.0
    val totalPayable = calcValues["totalPayable"] as? Double ?: 0.0
    val principalBorrowed = calcValues["principal"] as? Double ?: 0.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Text(t("calculator"), fontWeight = FontWeight.Bold, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
        Text("Get dynamic instant estimates and check cash flow", fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(14.dp))

        // Inputs Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = productPrice,
                    onValueChange = { productPrice = it },
                    label = { Text(t("product_price")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("calc_price"),
                    leadingIcon = { Icon(Icons.Default.CurrencyRupee, "") }
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = downPayment,
                    onValueChange = { downPayment = it },
                    label = { Text(t("down_payment")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("calc_down"),
                    leadingIcon = { Icon(Icons.Default.PriceCheck, "") }
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = interestRate,
                    onValueChange = { interestRate = it },
                    label = { Text(t("interest_rate")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("calc_rate"),
                    leadingIcon = { Icon(Icons.Default.Percent, "") }
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Tenure selector Slider
                Text("${t("tenure")}: $tenureMonths Months", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Slider(
                    value = tenureMonths.toFloat(),
                    onValueChange = { tenureMonths = it.toInt() },
                    valueRange = 3f..24f,
                    steps = 21,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = processingFee,
                    onValueChange = { processingFee = it },
                    label = { Text(t("processing_fee")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("calc_fee"),
                    leadingIcon = { Icon(Icons.Default.AccountBalance, "") }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Output results card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(t("monthly_emi"), fontWeight = FontWeight.Bold)
                    Text("₹${String.format("%,.2f", monthlyEmi)}/Month", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary, fontSize = 20.sp)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(t("total_payable"), fontSize = 13.sp)
                    Text("₹${String.format("%,.2f", totalPayable)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(t("total_interest"), fontSize = 13.sp)
                    Text("₹${String.format("%,.2f", totalInterest)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Custom Donut Chart represent Principal and Interest
        Text("Principal vs Interest Share", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Interactive Donut Chart on a pure Canvas
                val principalShareAngle = if (totalPayable > 0) {
                    ((principalBorrowed / totalPayable) * 360f).toFloat()
                } else 270f

                Canvas(modifier = Modifier.size(100.dp)) {
                    // Draw outer border circle
                    drawCircle(color = Color.LightGray.copy(0.3f), style = Stroke(width = 16f))

                    // Draw Principal sweep path
                    drawArc(
                        color = Color(0xFF00B4D8), // Turquoise
                        startAngle = -90f,
                        sweepAngle = principalShareAngle,
                        useCenter = false,
                        style = Stroke(width = 16f, cap = StrokeCap.Round)
                    )

                    // Draw Interest sweep path
                    drawArc(
                        color = Color(0xFFE94560), // Coral
                        startAngle = -90f + principalShareAngle,
                        sweepAngle = 360f - principalShareAngle,
                        useCenter = false,
                        style = Stroke(width = 16f, cap = StrokeCap.Round)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(12.dp).background(Color(0xFF00B4D8), RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Principal: ${if (totalPayable > 0) (principalBorrowed / totalPayable * 100).toInt() else 80}% (₹${String.format("%,.0f", principalBorrowed)})",
                            fontSize = 11.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(12.dp).background(Color(0xFFE94560), RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Interest: ${if (totalPayable > 0) (totalInterest / totalPayable * 100).toInt() else 20}% (₹${String.format("%,.0f", totalInterest)})",
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Amortization Schedule
        Text(t("payment_schedule"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(modifier = Modifier.height(8.dp))
        (1..tenureMonths).forEach { idx ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Month $idx", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Text("₹${String.format("%.2f", monthlyEmi)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                Text("Balance: ₹${String.format("%.0f", (totalPayable - (idx * monthlyEmi)).coerceAtLeast(0.0))}", fontSize = 11.sp, color = Color.Gray)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}


// ------ SCREEN 4: AI ASSISTANT CHATBOT ------
@Composable
fun AiChatbotScreen(viewModel: EmiViewModel) {
    val currentLang by viewModel.currentLanguage.collectAsState()
    fun t(key: String): String = LanguageHelper.translate(key, currentLang)

    val chatMessages by viewModel.aiChatMessages.collectAsState()
    val aiLoading by viewModel.aiLoading.collectAsState()

    var queryText by remember { mutableStateOf("") }
    val listState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.SmartToy, "", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text("NISHA Smart AI Assist", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Powered by Gemini 3.5 Flash", fontSize = 11.sp, color = Color.Gray)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Chat logs viewport
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(0.3f), RoundedCornerShape(12.dp))
                .padding(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                chatMessages.forEach { (msg, isUser) ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Surface(
                            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            contentColor = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(
                                topStart = 12.dp,
                                topEnd = 12.dp,
                                bottomStart = if (isUser) 12.dp else 0.dp,
                                bottomEnd = if (isUser) 0.dp else 12.dp
                            ),
                            tonalElevation = 2.dp,
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Text(msg, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                        }
                    }
                }

                if (aiLoading) {
                    Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.CenterStart) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Input row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = queryText,
                onValueChange = { queryText = it },
                placeholder = { Text("Ask about your upcoming EMI, interest rates etc...") },
                modifier = Modifier.weight(1f).testTag("chat_input"),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                maxLines = 2
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    viewModel.sendAiQuestion(queryText)
                    queryText = ""
                },
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .size(48.dp)
                    .testTag("chat_send_button")
            ) {
                Icon(Icons.Default.Send, "", tint = Color.White)
            }
        }
    }
}


// ------ SCREEN 5: ELIGIBILITY CHECKER & DOCUMENT KYC SYSTEM ------
@Composable
fun EligibilityAndKycScreen(viewModel: EmiViewModel) {
    val currentLang by viewModel.currentLanguage.collectAsState()
    fun t(key: String): String = LanguageHelper.translate(key, currentLang)

    val context = LocalContext.current
    val documents by viewModel.userDocuments.collectAsState()

    var salaryInput by remember { mutableStateOf("55000") }
    var existingEmiInput by remember { mutableStateOf("5000") }
    var calculationResult by remember { mutableStateOf<Map<String, Any>?>(null) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Eligibility Checker Section
        Text(t("eligibility_checker"), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
        Text("Analyze credit limit based on salary and existing commitments", fontSize = 11.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = salaryInput,
                    onValueChange = { salaryInput = it },
                    label = { Text("Your Net Monthly Income (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("el_salary")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = existingEmiInput,
                    onValueChange = { existingEmiInput = it },
                    label = { Text("Your Existing EMIs (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("el_emi")
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        val sal = salaryInput.toDoubleOrNull() ?: 0.0
                        val em = existingEmiInput.toDoubleOrNull() ?: 0.0
                        calculationResult = viewModel.checkEligibility(sal, em)
                    },
                    modifier = Modifier.fillMaxWidth().testTag("check_el_button")
                ) {
                    Text("Check Credit Eligibility Now")
                }
            }
        }

        // Render Results conditionally
        calculationResult?.let { res ->
            Spacer(modifier = Modifier.height(12.dp))
            val isApproved = res["approved"] as Boolean
            val maxEmi = res["maxAffordableEmi"] as Double
            val limit = res["creditLimit"] as Double
            val score = res["creditScore"] as Int
            val risk = res["riskProfile"] as String

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isApproved) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isApproved) "Congratulations! Eligible 🎉" else "Limit Exhausted/Low Score ⚠️",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (isApproved) Color(0xFF2E7D32) else Color(0xFFC62828)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Outstanding NISHA Credit Score Limit: ₹${String.format("%,.0f", limit)}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("Affordable Balance EMI Capacity: ₹${String.format("%,.0f", maxEmi)}/mo", fontSize = 12.sp)
                    Text("AI Risk Matrix Level: $risk", fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Document uploading center
        Text(t("docs_upload"), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
        Text("Upload Aadhaar and PAN securely to qualify for 0% downpayment", fontSize = 11.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.uploadDocumentSimulated("Aadhaar Card", "aadhaar_rahul_new.pdf")
                            Toast.makeText(context, "Aadhaar verified via Nisha Smart OCR scanner!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).testTag("upload_aadhaar"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Default.CloudUpload, null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Aadhaar", fontSize = 11.sp)
                    }
                    Button(
                        onClick = {
                            viewModel.uploadDocumentSimulated("PAN Card", "pan_rahul_current.png")
                            Toast.makeText(context, "PAN Card scanned correctly! Verified instantly.", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f).testTag("upload_pan"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Default.CloudUpload, null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PAN Card", fontSize = 11.sp)
                    }
                }
            }
        }

        // Verified list files
        if (documents.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text("Your Verified Documents Stack", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(6.dp))
            documents.forEach { doc ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(doc.documentType, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(t("verified"), color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        Text("Filename: ${doc.fileName}", fontSize = 10.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(doc.fileContentPlaceholder, fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Support Tickets
        Text("Raise Support Assistance Tickets", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(8.dp))
        var ticketSub by remember { mutableStateOf("") }
        var ticketDesc by remember { mutableStateOf("") }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = ticketSub,
                    onValueChange = { ticketSub = it },
                    label = { Text("Subject (e.g. EMI status update)") },
                    modifier = Modifier.fillMaxWidth().testTag("ticket_sub")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = ticketDesc,
                    onValueChange = { ticketDesc = it },
                    label = { Text("Detailed Description") },
                    modifier = Modifier.fillMaxWidth().testTag("ticket_desc")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (ticketSub.isNotBlank() && ticketDesc.isNotBlank()) {
                            viewModel.createSupportTicket(ticketSub, ticketDesc)
                            ticketSub = ""
                            ticketDesc = ""
                            Toast.makeText(context, "Support Ticket filed! Assigned to Collection Agent", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("raise_ticket")
                ) {
                    Text("Raise Ticket")
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}


// ------ SCREEN 6: ADMIN PANEL FOR LOAN MANAGEMENT & SYSTEM STATS ------
@Composable
fun AdminPanelScreen(viewModel: EmiViewModel) {
    val context = LocalContext.current
    val allLoans by viewModel.allLoans.collectAsState()
    val allPayments by viewModel.allPayments.collectAsState()
    val allUsers by viewModel.allUsers.collectAsState()

    var assignUser by remember { mutableStateOf("demo@nishaemi.com") }
    var assignProduct by remember { mutableStateOf("Apple iPhone 15 Pro Max") }
    var assignCategory by remember { mutableStateOf("Mobile") }
    var assignPrice by remember { mutableStateOf("140000") }
    var assignDown by remember { mutableStateOf("30000") }
    var assignRate by remember { mutableStateOf("11.5") }
    var assignTenure by remember { mutableStateOf("12") }

    var announceTitle by remember { mutableStateOf("") }
    var announceMsg by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Text("NISHA Admin Control Suite", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
        Text("Corporate overview and instant telemetry details", fontSize = 12.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(14.dp))

        // Super Admin secure privilege suite check
        val activeUserSessionState by viewModel.currentUser.collectAsState()
        val isSuperAdmin = activeUserSessionState?.role == "Super Admin"

        // Render Super Admin exclusive container
        if (isSuperAdmin) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E2F)), // Custom dark professional background
                border = BorderStroke(1.2.dp, Color(0xFFFFD700).copy(0.4f)) // Gold glowing border
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AdminPanelSettings, null, tint = Color(0xFFFFD700), modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("SUPER ADMIN ROLE CONTROLLER", fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color.White, letterSpacing = 1.sp)
                                Text("Real-time database hierarchy & privileges", fontSize = 10.sp, color = Color.LightGray)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFFFD700).copy(0.15f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("ROOT PRIVILEGES", fontSize = 8.sp, color = Color(0xFFFFD700), fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Elevate, promote, or adjust the security roles of any account instantly. Modifying roles takes effect immediately and updates navigation visibility.", fontSize = 11.sp, color = Color.LightGray)
                    Spacer(modifier = Modifier.height(14.dp))

                    // Users elevation table
                    allUsers.forEach { u ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .background(Color.White.copy(0.04f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.3f)) {
                                Text(u.fullName, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
                                Text("${u.id} • ${u.phone}", color = Color.Gray, fontSize = 9.sp)
                            }

                            // Role controls
                            var expandRoleSelectMenu by remember { mutableStateOf(false) }
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                                Button(
                                    onClick = { expandRoleSelectMenu = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(0.2f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text(u.role, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Icon(Icons.Default.ArrowDropDown, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                                }
                                DropdownMenu(
                                    expanded = expandRoleSelectMenu,
                                    onDismissRequest = { expandRoleSelectMenu = false }
                                ) {
                                    listOf("User", "Agent", "Admin", "Super Admin").forEach { targetRole ->
                                        DropdownMenuItem(
                                            text = { Text(targetRole, fontWeight = FontWeight.SemiBold) },
                                            onClick = {
                                                viewModel.changeUserRoleBySuperAdmin(u.id, targetRole)
                                                expandRoleSelectMenu = false
                                                Toast.makeText(context, "${u.fullName} role updated to $targetRole", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // General admin notification about super admin panel invisibility
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(0.3f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(0.06f))
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("SUPER ADMIN PRIVILEGE PANEL LOCKED", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text("Only Super Admins can configure system roles and databases.", fontSize = 9.sp, color = Color.Gray)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Analytical summary cards
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Repayment Collections Portfolio", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Active Users", fontSize = 11.sp)
                        Text("${allUsers.size}", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    Column {
                        Text("Total Granted", fontSize = 11.sp)
                        Text("₹${String.format("%,.0f", allLoans.sumOf { it.price })}", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    Column {
                        Text("Paid Back", fontSize = 11.sp)
                        Text("₹${String.format("%,.0f", allPayments.filter { it.status == "Success" }.sumOf { it.amount })}", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color(0xFF2E7D32))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ASSIGN NEW LOAN
        Text("Direct Customer Loan Provisioning", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = assignUser,
                    onValueChange = { assignUser = it },
                    label = { Text("Customer Email ID") },
                    modifier = Modifier.fillMaxWidth().testTag("assign_email")
                )
                OutlinedTextField(
                    value = assignProduct,
                    onValueChange = { assignProduct = it },
                    label = { Text("Electronics Item Name") },
                    modifier = Modifier.fillMaxWidth().testTag("assign_product")
                )
                OutlinedTextField(
                    value = assignCategory,
                    onValueChange = { assignCategory = it },
                    label = { Text("Category (Mobile/Laptop/TV)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = assignPrice,
                    onValueChange = { assignPrice = it },
                    label = { Text("Product Ticket Price (₹)") },
                    modifier = Modifier.fillMaxWidth().testTag("assign_price")
                )
                OutlinedTextField(
                    value = assignDown,
                    onValueChange = { assignDown = it },
                    label = { Text("Downpayment Collected (₹)") },
                    modifier = Modifier.fillMaxWidth().testTag("assign_down")
                )
                OutlinedTextField(
                    value = assignRate,
                    onValueChange = { assignRate = it },
                    label = { Text("Interest Rate Charged (%)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = assignTenure,
                    onValueChange = { assignTenure = it },
                    label = { Text("Tenure Choice (3/6/12/24m)") },
                    modifier = Modifier.fillMaxWidth().testTag("assign_tenure")
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        val priceVal = assignPrice.toDoubleOrNull() ?: 10000.0
                        val downVal = assignDown.toDoubleOrNull() ?: 0.0
                        val tenureVal = assignTenure.toIntOrNull() ?: 12
                        val interestVal = assignRate.toDoubleOrNull() ?: 12.0

                        viewModel.assignNewLoan(
                            assignUser, assignProduct, assignCategory, priceVal, downVal, tenureVal, interestVal
                        )
                        Toast.makeText(context, "Success: Provided customized loan & created EMI schedule!", Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("assign_loan_button")
                ) {
                    Text("Provision Smart Loan")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // SEND SYSTEM REMINDER SYSTEM
        Text("Trigger AI Corporate Reminders", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Select target window parameters below to broadcast SMS & WhatsApp reminders:", fontSize = 12.sp, color = Color.Gray)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            Toast.makeText(context, "SMS and WhatsApp alert dispatched to customers due in 3 days!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Text("3 Days Prior", fontSize = 11.sp)
                    }
                    Button(
                        onClick = {
                            Toast.makeText(context, "Urgent Notice broadcast to all overdue bounced loan accounts!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Text("Overdue Notice", fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // UPLOAD ANNOUNCEMENT
        Text("Publish News Announcements", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = announceTitle,
                    onValueChange = { announceTitle = it },
                    label = { Text("News Title") },
                    modifier = Modifier.fillMaxWidth().testTag("announce_title")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = announceMsg,
                    onValueChange = { announceMsg = it },
                    label = { Text("Full Message Text") },
                    modifier = Modifier.fillMaxWidth().testTag("announce_msg")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        if (announceTitle.isNotBlank() && announceMsg.isNotBlank()) {
                            viewModel.postAnnouncement(announceTitle, announceMsg)
                            announceTitle = ""
                            announceMsg = ""
                            Toast.makeText(context, "Announcement Published Live to Client Feed!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("publish_announcement")
                ) {
                    Text("Publish Announcement")
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}


// ------ SCREEN 7: EMPLOYEE/AGENT PORTAL SCREEN ------
@Composable
fun AgentPanelScreen(viewModel: EmiViewModel) {
    val context = LocalContext.current
    val allPayments by viewModel.allPayments.collectAsState()
    val allUsers by viewModel.allUsers.collectAsState()
    val allLoans by viewModel.allLoans.collectAsState()

    // Show payments under collection (Overdue, Bounce or Pending)
    val collectionTargetPayments = allPayments.filter {
        it.status == "Bounce" || it.status == "Overdue" || it.status == "Pending"
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.SupportAgent, "", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text("Collection & Recovery Agent Desk", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Vikram Singh - Pro Staff Suite", fontSize = 11.sp, color = Color.Gray)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(0.4f))
        ) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Assigned Customer recovery count:", fontSize = 13.sp)
                Text("${collectionTargetPayments.size} Actions Pending", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (collectionTargetPayments.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Excellent: Zero outstanding or overdue installments assigned to you today!", textAlign = TextAlign.Center)
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
            ) {
                collectionTargetPayments.forEach { pmt ->
                    val underlyingLoan = allLoans.firstOrNull { it.id == pmt.loanId }
                    val clientProfile = underlyingLoan?.let { ln -> allUsers.firstOrNull { it.id == ln.userId } }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Installment #${pmt.installmentNo}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFFD32F2F).copy(0.12f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(pmt.status, fontSize = 9.sp, color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Product: ${underlyingLoan?.productName ?: "Electronic Item"}", fontSize = 12.sp)
                            Text("Client: ${clientProfile?.fullName ?: "Rahul Sharma"}", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text("Phone: ${clientProfile?.phone ?: "+91 98765-43210"}", fontSize = 12.sp)
                            Text("EMI Value: ₹${String.format("%.2f", pmt.amount)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        // Trigger system SMS callback
                                        Toast.makeText(context, "Dispatched WhatsApp link & recovery follow-up notification directly to ${clientProfile?.fullName}!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f).height(32.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(Icons.Default.SendToMobile, "", modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Ping WhatsApp", fontSize = 11.sp)
                                }
                                Button(
                                    onClick = {
                                        viewModel.payEmiNow(pmt.id, "Cash")
                                        Toast.makeText(context, "Updated: Cash Collection accepted by Agent Vikram Singh. Status synced!", Toast.LENGTH_LONG).show()
                                    },
                                    modifier = Modifier.weight(1f).height(32.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(Icons.Default.PriceCheck, "", modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Collect Payment", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
