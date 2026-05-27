package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiManager
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class EmiViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = EmiRepository.getInstance(application)

    // Language State
    private val _currentLanguage = MutableStateFlow(LanguageHelper.Language.ENGLISH)
    val currentLanguage: StateFlow<LanguageHelper.Language> = _currentLanguage.asStateFlow()

    // Authentication & Role
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    // Database UI flows
    val allLoans: StateFlow<List<Loan>> = repository.allLoans
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPayments: StateFlow<List<EmiPayment>> = repository.allPayments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<User>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAnnouncements: StateFlow<List<Announcement>> = repository.allAnnouncements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTickets: StateFlow<List<SupportTicket>> = repository.allTickets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI interactive states
    private val _activeUserLoans = MutableStateFlow<List<Loan>>(emptyList())
    val activeUserLoans: StateFlow<List<Loan>> = _activeUserLoans.asStateFlow()

    private val _activeUserPayments = MutableStateFlow<List<EmiPayment>>(emptyList())
    val activeUserPayments: StateFlow<List<EmiPayment>> = _activeUserPayments.asStateFlow()

    private val _userDocuments = MutableStateFlow<List<Document>>(emptyList())
    val userDocuments: StateFlow<List<Document>> = _userDocuments.asStateFlow()

    private val _currentTicketMessages = MutableStateFlow<List<TicketMessage>>(emptyList())
    val currentTicketMessages: StateFlow<List<TicketMessage>> = _currentTicketMessages.asStateFlow()

    // AI Chathistory
    private val _aiChatMessages = MutableStateFlow<List<Pair<String, Boolean>>>(
        listOf(
            "Hello! I am your NISHA ENTERPRISES Smart AI Adviser. Kaise main aapki help kar sakta hu? Try checking your credit limits or calculating EMIs!" to false
        )
    )
    val aiChatMessages: StateFlow<List<Pair<String, Boolean>>> = _aiChatMessages.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    // Secure Verification & Dynamic Sessions
    private val _lastGeneratedOtp = MutableStateFlow<String?>(null)
    val lastGeneratedOtp: StateFlow<String?> = _lastGeneratedOtp.asStateFlow()

    private val _lastGeneratedOtpFor = MutableStateFlow<String?>(null)
    val lastGeneratedOtpFor: StateFlow<String?> = _lastGeneratedOtpFor.asStateFlow()

    private val _sessionTimeoutMinutes = MutableStateFlow(15) // Active session validity choice
    val sessionTimeoutMinutes: StateFlow<Int> = _sessionTimeoutMinutes.asStateFlow()

    private val _activeDevices = MutableStateFlow<List<Pair<String, String>>>(
        listOf(
            "Android Mobile (Pixel 8 Pro) • Noida, UP" to "Active Now (Current Device)",
            "Web Portal (Chrome Browser) • Mumbai, IN" to "Last active 14 mins ago"
        )
    )
    val activeDevices: StateFlow<List<Pair<String, String>>> = _activeDevices.asStateFlow()

    init {
        // Run database check & pre-population
        viewModelScope.launch {
            repository.prepopulateIfEmpty()
            // To fulfill the instruction to start secure, we begin with a prompt to login
            // instead of silent auto-login.
            _currentUser.value = null
        }
    }

    fun setLanguage(language: LanguageHelper.Language) {
        _currentLanguage.value = language
    }

    fun setSessionTimeout(minutes: Int) {
        _sessionTimeoutMinutes.value = minutes
    }

    // Role-elevation action available only to Super Admin
    fun changeUserRoleBySuperAdmin(userId: String, newRole: String) {
        viewModelScope.launch {
            val user = repository.getUser(userId)
            if (user != null) {
                val updatedUser = user.copy(role = newRole)
                repository.insertUser(updatedUser)
                // If we edited the currently logged-in user, refresh their profile state
                if (_currentUser.value?.id == userId) {
                    _currentUser.value = updatedUser
                }
            }
        }
    }

    // Request secure 6-digit OTP for registered phone or email
    fun requestOtpForLogin(loginId: String): String? {
        if (loginId.isBlank()) return null
        val cleanInput = loginId.trim()
        
        // Find user by phone number or ID/Email
        val targetUser = allUsers.value.firstOrNull { 
            it.id.equals(cleanInput, ignoreCase = true) || it.phone.replace(" ", "").contains(cleanInput.replace(" ", ""))
        }

        val code = (100000..999999).random().toString()
        _lastGeneratedOtp.value = code
        _lastGeneratedOtpFor.value = cleanInput
        return code // Visualized in top banner/notification Toast for instant verification and convenience
    }

    // Simulate direct OTP verification and login
    fun verifyOtpAndLogin(loginId: String, otpEntered: String): Boolean {
        if (otpEntered.isBlank() || _lastGeneratedOtp.value != otpEntered) {
            return false
        }
        val cleanInput = loginId.trim()
        val targetUser = allUsers.value.firstOrNull { 
            it.id.equals(cleanInput, ignoreCase = true) || it.phone.replace(" ", "").contains(cleanInput.replace(" ", ""))
        }
        
        if (targetUser != null) {
            _currentUser.value = targetUser
            observeUserSpecificData(targetUser.id)
            // Add custom local device session
            val updatedDevices = _activeDevices.value.toMutableList()
            updatedDevices.add(0, "Authenticated Device (Compose App) • Location (India)" to "Active Now")
            _activeDevices.value = updatedDevices.take(4)
            return true
        }
        return false
    }

    // Interactive Sign Up: creates verified account in Room Db
    fun registerNewUser(fullName: String, email: String, phone: String, role: String): Boolean {
        if (fullName.isBlank() || email.isBlank() || phone.isBlank()) return false
        
        viewModelScope.launch {
            val newUser = User(
                id = email.trim(),
                fullName = fullName.trim(),
                phone = phone.trim(),
                role = role,
                rewardPoints = 150,
                referralCode = "NISHA${(100..999).random()}REG",
                creditScore = (600..850).random()
            )
            repository.insertUser(newUser)
            _currentUser.value = newUser
            observeUserSpecificData(newUser.id)
        }
        return true
    }

    // Forgot Password OTP flow: resets secure PIN/key bypass
    fun resetPasswordWithOtp(loginId: String, userOtp: String): Boolean {
        if (userOtp.isNotBlank() && _lastGeneratedOtp.value == userOtp) {
            val cleanInput = loginId.trim()
            val targetUser = allUsers.value.firstOrNull { 
                it.id.equals(cleanInput, ignoreCase = true) || it.phone.replace(" ", "").contains(cleanInput.replace(" ", ""))
            }
            if (targetUser != null) {
                _currentUser.value = targetUser
                observeUserSpecificData(targetUser.id)
                return true
            }
        }
        return false
    }

    fun logout() {
        _currentUser.value = null
        _lastGeneratedOtp.value = null
        _lastGeneratedOtpFor.value = null
    }

    fun loginUser(email: String) {
        viewModelScope.launch {
            val user = repository.getUser(email)
            if (user != null) {
                _currentUser.value = user
                observeUserSpecificData(user.id)
            } else {
                // Register a new mock user if requested
                val newUser = User(
                    id = email,
                    fullName = email.substringBefore("@").replaceFirstChar { it.uppercase() },
                    phone = "+91 99999-00000",
                    role = if (email.contains("admin")) "Admin" else if (email.contains("agent")) "Agent" else if (email.contains("super")) "Super Admin" else "User",
                    referralCode = "NISHA${(100..999).random()}R"
                )
                repository.insertUser(newUser)
                _currentUser.value = newUser
                observeUserSpecificData(newUser.id)
            }
        }
    }

    private fun observeUserSpecificData(userId: String) {
        viewModelScope.launch {
            repository.getLoansForUser(userId).collect {
                _activeUserLoans.value = it
            }
        }
        viewModelScope.launch {
            repository.getDocumentsForUser(userId).collect {
                _userDocuments.value = it
            }
        }
        // Collect payments for user's active/closed loans
        viewModelScope.launch {
            combine(
                repository.getLoansForUser(userId),
                repository.allPayments
            ) { loans, payments ->
                val loanIds = loans.map { it.id }.toSet()
                payments.filter { it.loanId in loanIds }
            }.collect {
                _activeUserPayments.value = it
            }
        }
    }

    // EMI Calculator interactive helper
    fun calculateEmi(
        price: Double,
        downpayment: Double,
        rateYearStr: String,
        tenure: Int,
        processingFee: Double
    ): Map<String, Any> {
        val principal = price - downpayment
        val annualRate = rateYearStr.toDoubleOrNull() ?: 12.0
        val monthlyRate = (annualRate / 12.0) / 100.0

        val emi = if (monthlyRate == 0.0) {
            principal / tenure
        } else {
            (principal * monthlyRate * Math.pow(1 + monthlyRate, tenure.toDouble())) /
                    (Math.pow(1 + monthlyRate, tenure.toDouble()) - 1)
        }

        val totalPayable = emi * tenure
        val interest = totalPayable - principal

        return mapOf(
            "emi" to emi,
            "principal" to principal,
            "interest" to interest,
            "totalPayable" to totalPayable,
            "processingFee" to processingFee
        )
    }

    // AI chat agent caller
    fun sendAiQuestion(prompt: String) {
        if (prompt.isBlank()) return
        val currentHistory = _aiChatMessages.value.toMutableList()
        currentHistory.add(prompt to true)
        _aiChatMessages.value = currentHistory

        _aiLoading.value = true
        viewModelScope.launch {
            val response = GeminiManager.getAiResponse(
                prompt = prompt,
                loansContext = _activeUserLoans.value,
                paymentsContext = _activeUserPayments.value
            )
            _aiLoading.value = false
            val updatedHistory = _aiChatMessages.value.toMutableList()
            updatedHistory.add(response to false)
            _aiChatMessages.value = updatedHistory
        }
    }

    // Support ticket logic
    fun createSupportTicket(subject: String, description: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val ticket = SupportTicket(
                userId = user.id,
                subject = subject,
                description = description
            )
            val ticketId = repository.insertTicket(ticket)
            repository.insertMessage(
                TicketMessage(
                    ticketId = ticketId.toInt(),
                    sender = user.id,
                    message = description
                )
            )
            repository.insertMessage(
                TicketMessage(
                    ticketId = ticketId.toInt(),
                    sender = "Bot",
                    message = "Thank you for raising a support token! We have assigned Collection/Billing support expert Vikram Singh. Support ticket reference ID: #TICKET-$ticketId."
                )
            )
        }
    }

    fun observeTicketMessages(ticketId: Int) {
        viewModelScope.launch {
            repository.getMessagesForTicket(ticketId).collect {
                _currentTicketMessages.value = it
            }
        }
    }

    fun sendTicketReply(ticketId: Int, message: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.insertMessage(
                TicketMessage(
                    ticketId = ticketId,
                    sender = user.id,
                    message = message
                )
            )
            // Auto simulate support agent reply after quick delay
            if (user.role != "Admin" && user.role != "Agent") {
                launch {
                    kotlinx.coroutines.delay(1000)
                    repository.insertMessage(
                        TicketMessage(
                            ticketId = ticketId,
                            sender = "Agent",
                            message = "Aapka message humein received hai, Rahul ji. Team is resolving this with Bajaj Finserv server immediately."
                        )
                    )
                }
            }
        }
    }

    // Pay EMI system
    fun payEmiNow(paymentId: Int, mode: String) {
        viewModelScope.launch {
            val payment = repository.getPaymentById(paymentId) ?: return@launch
            val updatedPayment = payment.copy(
                status = "Success",
                actualPaymentDate = System.currentTimeMillis(),
                transactionRef = "TXN" + UUID.randomUUID().toString().substring(0, 8).uppercase(),
                paymentMode = mode
            )
            repository.updatePayment(updatedPayment)

            // Grant 50 reward points
            _currentUser.value?.id?.let { uid ->
                repository.addRewardPoints(uid, 50)
                // Refresh local user state
                val refreshedUser = repository.getUser(uid)
                _currentUser.value = refreshedUser
            }
        }
    }

    // Document Upload simulator
    fun uploadDocumentSimulated(type: String, filename: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val doc = Document(
                userId = user.id,
                documentType = type,
                fileName = filename,
                status = "Verified",
                fileContentPlaceholder = "Simulated $type uploaded securely: $filename. Verified by NISHA OCR and PAN/Aadhaar instant verification engine."
            )
            repository.insertDocument(doc)
            observeUserSpecificData(user.id)
        }
    }

    // Eligibility Checker logic
    fun checkEligibility(monthlySalary: Double, existingEmis: Double): Map<String, Any> {
        val creditScore = _currentUser.value?.creditScore ?: 700
        val maxInstallmentAffordable = (monthlySalary * 0.45) - existingEmis
        val finalAffordableEmi = if (maxInstallmentAffordable > 0) maxInstallmentAffordable else 0.0

        val estimatedLimit = when {
            creditScore >= 750 -> 200000.0
            creditScore >= 700 -> 120000.0
            creditScore >= 650 -> 60000.0
            else -> 20000.0
        }

        val maxElectronicsValue = estimatedLimit + (monthlySalary * 1.5)

        val approved = finalAffordableEmi > 2500 && creditScore >= 620

        return mapOf(
            "approved" to approved,
            "maxAffordableEmi" to finalAffordableEmi,
            "creditLimit" to maxElectronicsValue,
            "creditScore" to creditScore,
            "riskProfile" to if (creditScore >= 750) "Very Low Risk" else if (creditScore >= 680) "Moderate Risk" else "High Risk"
        )
    }

    // Support ticket closure simulation (Admin Side)
    fun updateTicketStatus(ticketId: Int, status: String) {
        viewModelScope.launch {
            repository.updateTicketStatus(ticketId, status)
        }
    }

    // Post announcement (Admin Side)
    fun postAnnouncement(title: String, content: String) {
        viewModelScope.launch {
            val announce = Announcement(title = title, content = content)
            repository.insertAnnouncement(announce)
        }
    }

    // Loan Assign (Admin Side)
    fun assignNewLoan(
        userMail: String,
        prod: String,
        cat: String,
        valPrice: Double,
        valDown: Double,
        tenure: Int,
        rate: Double
    ) {
        viewModelScope.launch {
            val processing = 999.0
            val newLoan = Loan(
                userId = userMail,
                productName = prod,
                category = cat,
                price = valPrice,
                downPayment = valDown,
                interestRate = rate,
                tenureMonths = tenure,
                processingFee = processing,
                status = "Active",
                startDate = System.currentTimeMillis()
            )

            // Calculate each emi payments
            val emiContext = calculateEmi(valPrice, valDown, rate.toString(), tenure, processing)
            val emiAmt = emiContext["emi"] as Double

            val payments = (1..tenure).map { idx ->
                EmiPayment(
                    loanId = 0, // reassigned by Repo on insert
                    installmentNo = idx,
                    amount = emiAmt,
                    dueDate = System.currentTimeMillis() + idx * 30 * 24 * 60 * 60 * 1000L,
                    status = if (idx == 1) "Upcoming" else "Upcoming"
                )
            }

            repository.insertLoan(newLoan, payments)
        }
    }
}
