package com.example.data

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EmiRepository(private val db: AppDatabase) {

    val allUsers: Flow<List<User>> = db.userDao().getAllUsers()
    val allLoans: Flow<List<Loan>> = db.loanDao().getAllLoans()
    val allPayments: Flow<List<EmiPayment>> = db.emiPaymentDao().getAllPayments()
    val allTickets: Flow<List<SupportTicket>> = db.supportTicketDao().getAllTickets()
    val allAnnouncements: Flow<List<Announcement>> = db.announcementDao().getAllAnnouncements()

    suspend fun getUser(userId: String): User? = withContext(Dispatchers.IO) {
        db.userDao().getUserById(userId)
    }

    suspend fun insertUser(user: User) = withContext(Dispatchers.IO) {
        db.userDao().insertUser(user)
    }

    suspend fun addRewardPoints(userId: String, points: Int) = withContext(Dispatchers.IO) {
        db.userDao().addRewardPoints(userId, points)
    }

    fun getLoansForUser(userId: String): Flow<List<Loan>> {
        return db.loanDao().getLoansForUser(userId)
    }

    suspend fun getLoanById(loanId: Int): Loan? = withContext(Dispatchers.IO) {
        db.loanDao().getLoanById(loanId)
    }

    suspend fun insertLoan(loan: Loan, payments: List<EmiPayment>) = withContext(Dispatchers.IO) {
        val loanId = db.loanDao().insertLoan(loan).toInt()
        val updatedPayments = payments.map { it.copy(loanId = loanId) }
        db.emiPaymentDao().insertPayments(updatedPayments)
    }

    suspend fun updateLoanStatus(loanId: Int, status: String) = withContext(Dispatchers.IO) {
        db.loanDao().updateLoanStatus(loanId, status)
    }

    fun getPaymentsForLoan(loanId: Int): Flow<List<EmiPayment>> {
        return db.emiPaymentDao().getPaymentsForLoan(loanId)
    }

    suspend fun updatePayment(payment: EmiPayment) = withContext(Dispatchers.IO) {
        db.emiPaymentDao().updatePayment(payment)
    }

    suspend fun getPaymentById(paymentId: Int): EmiPayment? = withContext(Dispatchers.IO) {
        db.emiPaymentDao().getPaymentById(paymentId)
    }

    fun getDocumentsForUser(userId: String): Flow<List<Document>> {
        return db.documentDao().getDocumentsForUser(userId)
    }

    suspend fun insertDocument(document: Document) = withContext(Dispatchers.IO) {
        db.documentDao().insertDocument(document)
    }

    fun getTicketsForUser(userId: String): Flow<List<SupportTicket>> {
        return db.supportTicketDao().getTicketsForUser(userId)
    }

    suspend fun insertTicket(ticket: SupportTicket): Long = withContext(Dispatchers.IO) {
        db.supportTicketDao().insertTicket(ticket)
    }

    suspend fun updateTicketStatus(ticketId: Int, status: String) = withContext(Dispatchers.IO) {
        db.supportTicketDao().updateTicketStatus(ticketId, status)
    }

    fun getMessagesForTicket(ticketId: Int): Flow<List<TicketMessage>> {
        return db.supportTicketDao().getMessagesForTicket(ticketId)
    }

    suspend fun insertMessage(message: TicketMessage) = withContext(Dispatchers.IO) {
        db.supportTicketDao().insertMessage(message)
    }

    suspend fun insertAnnouncement(announcement: Announcement) = withContext(Dispatchers.IO) {
        db.announcementDao().insertAnnouncement(announcement)
    }

    // --- PRE-POPULATE DATABASE WITH COMPLEX FINTECH DUMMY DATA ---

    suspend fun prepopulateIfEmpty() = withContext(Dispatchers.IO) {
        val count = db.userDao().getUserById("demo@nishaemi.com")
        if (count == null) {
            // 1. Create Users
            val demoUser = User(
                id = "demo@nishaemi.com",
                fullName = "Rahul Sharma",
                phone = "+91 98765-43210",
                role = "User",
                rewardPoints = 450,
                referralCode = "NISHA450R",
                creditScore = 785
            )
            val adminUser = User(
                id = "admin@nishaemi.com",
                fullName = "Nisha Gupta (CEO)",
                phone = "+91 99999-88888",
                role = "Admin",
                rewardPoints = 0,
                referralCode = "NISHABOSS",
                creditScore = 850
            )
            val agentUser = User(
                id = "agent@nishaemi.com",
                fullName = "Vikram Singh (Collection Pro)",
                phone = "+91 88888-77777",
                role = "Agent",
                rewardPoints = 120,
                referralCode = "NISHACOLLECT",
                creditScore = 710
            )
            val superUser = User(
                id = "super@nishaemi.com",
                fullName = "Aditya Arya (System Chief)",
                phone = "+91 90000-11111",
                role = "Super Admin",
                rewardPoints = 999,
                referralCode = "NISHASUPER",
                creditScore = 890
            )

            db.userDao().insertUser(demoUser)
            db.userDao().insertUser(adminUser)
            db.userDao().insertUser(agentUser)
            db.userDao().insertUser(superUser)

            // 2. Create Active and Closed Loans for demo@nishaemi.com
            // Loan 1: Samsung Galaxy Ultra (Active)
            val loan1 = Loan(
                id = 1,
                userId = "demo@nishaemi.com",
                productName = "Samsung Galaxy S24 Ultra",
                category = "Mobile",
                price = 120000.0,
                downPayment = 20000.0,
                interestRate = 12.0,
                tenureMonths = 12,
                processingFee = 1500.0,
                status = "Active",
                startDate = System.currentTimeMillis() - 90 * 24 * 60 * 60 * 1000L // 3 months ago
            )
            db.loanDao().insertLoan(loan1)

            // Loan 2: Apple MacBook Pro 14" (Closed)
            val loan2 = Loan(
                id = 2,
                userId = "demo@nishaemi.com",
                productName = "Apple MacBook Pro M3",
                category = "Laptop",
                price = 160000.0,
                downPayment = 40000.0,
                interestRate = 10.0,
                tenureMonths = 6,
                processingFee = 2000.0,
                status = "Closed",
                startDate = System.currentTimeMillis() - 210 * 24 * 60 * 60 * 1000L // 7 months ago
            )
            db.loanDao().insertLoan(loan2)

            // Loan 3: OnePlus Smart TV (Pending Approval / Upcoming)
            val loan3 = Loan(
                id = 3,
                userId = "demo@nishaemi.com",
                productName = "OnePlus QLED TV 55\"",
                category = "TV",
                price = 50000.0,
                downPayment = 10000.0,
                interestRate = 14.0,
                tenureMonths = 6,
                processingFee = 999.0,
                status = "Pending Approval",
                startDate = System.currentTimeMillis()
            )
            db.loanDao().insertLoan(loan3)

            // 3. Payments for Samsung Galaxy S24 Ultra (Loan 1, Principal: 100k, 12 months EMI ~ 9.3k)
            val emiAmount1 = 9333.33
            val monthMs = 30 * 24 * 60 * 60 * 1000L
            val now = System.currentTimeMillis()

            val pmts1 = listOf(
                EmiPayment(id = 1, loanId = 1, installmentNo = 1, amount = emiAmount1, dueDate = now - 60 * 24 * 60 * 60 * 1000L, actualPaymentDate = now - 60 * 24 * 60 * 60 * 1000L, status = "Success", transactionRef = "TXN873491203", paymentMode = "UPI"),
                EmiPayment(id = 2, loanId = 1, installmentNo = 2, amount = emiAmount1, dueDate = now - 30 * 24 * 60 * 60 * 1000L, actualPaymentDate = now - 28 * 24 * 60 * 60 * 1000L, status = "Success", transactionRef = "TXN493019482", paymentMode = "Bajaj Finserv"),
                EmiPayment(id = 3, loanId = 1, installmentNo = 3, amount = emiAmount1, dueDate = now - 1 * 24 * 60 * 60 * 1000L, actualPaymentDate = null, status = "Bounce", transactionRef = null, paymentMode = null), // bounced/overdue yesterday
                EmiPayment(id = 4, loanId = 1, installmentNo = 4, amount = emiAmount1, dueDate = now + 29 * 24 * 60 * 60 * 1000L, actualPaymentDate = null, status = "Upcoming", transactionRef = null, paymentMode = null),
                EmiPayment(id = 5, loanId = 1, installmentNo = 5, amount = emiAmount1, dueDate = now + 59 * 24 * 60 * 60 * 1000L, actualPaymentDate = null, status = "Upcoming", transactionRef = null, paymentMode = null),
                EmiPayment(id = 6, loanId = 1, installmentNo = 6, amount = emiAmount1, dueDate = now + 89 * 24 * 60 * 60 * 1000L, actualPaymentDate = null, status = "Upcoming", transactionRef = null, paymentMode = null),
                EmiPayment(id = 7, loanId = 1, installmentNo = 7, amount = emiAmount1, dueDate = now + 119 * 24 * 60 * 60 * 1000L, actualPaymentDate = null, status = "Upcoming", transactionRef = null, paymentMode = null),
                EmiPayment(id = 8, loanId = 1, installmentNo = 8, amount = emiAmount1, dueDate = now + 149 * 24 * 60 * 60 * 1000L, actualPaymentDate = null, status = "Upcoming", transactionRef = null, paymentMode = null),
                EmiPayment(id = 9, loanId = 1, installmentNo = 9, amount = emiAmount1, dueDate = now + 179 * 24 * 60 * 60 * 1000L, actualPaymentDate = null, status = "Upcoming", transactionRef = null, paymentMode = null),
                EmiPayment(id = 10, loanId = 1, installmentNo = 10, amount = emiAmount1, dueDate = now + 209 * 24 * 60 * 60 * 1000L, actualPaymentDate = null, status = "Upcoming", transactionRef = null, paymentMode = null),
                EmiPayment(id = 11, loanId = 1, installmentNo = 11, amount = emiAmount1, dueDate = now + 239 * 24 * 60 * 60 * 1000L, actualPaymentDate = null, status = "Upcoming", transactionRef = null, paymentMode = null),
                EmiPayment(id = 12, loanId = 1, installmentNo = 12, amount = emiAmount1, dueDate = now + 269 * 24 * 60 * 60 * 1000L, actualPaymentDate = null, status = "Upcoming", transactionRef = null, paymentMode = null)
            )
            db.emiPaymentDao().insertPayments(pmts1)

            // Closed MacBook Loan payments (all 6 successful)
            val emiAmount2 = 21000.0
            val pmts2 = (1..6).map { idx ->
                EmiPayment(
                    id = 100 + idx,
                    loanId = 2,
                    installmentNo = idx,
                    amount = emiAmount2,
                    dueDate = now - (210 - (idx - 1) * 30) * 24 * 60 * 60 * 1000L,
                    actualPaymentDate = now - (210 - (idx - 1) * 30) * 24 * 60 * 60 * 1000L + 12 * 60 * 60 * 1000L,
                    status = "Success",
                    transactionRef = "TXNMBP$idx",
                    paymentMode = "UPI"
                )
            }
            db.emiPaymentDao().insertPayments(pmts2)

            // 4. Create Documents
            val doc1 = Document(id = 1, userId = "demo@nishaemi.com", documentType = "Aadhaar Card", fileName = "aadhaar_verified.pdf", uploadDate = now - 92 * monthMs, status = "Verified", fileContentPlaceholder = "UIDAI Aadhaar Card: XXXX-XXXX-5524, Holder: Rahul Sharma, DOB: 14-08-1994, Address: Sector 62, Noida, UP.")
            val doc2 = Document(id = 2, userId = "demo@nishaemi.com", documentType = "PAN Card", fileName = "pan_card.png", uploadDate = now - 92 * monthMs, status = "Verified", fileContentPlaceholder = "Income Tax India: PAN AGYPS8811K, Holder: Rahul Sharma, DOB: 14-08-1994.")
            val doc3 = Document(id = 3, userId = "demo@nishaemi.com", documentType = "Income Proof", fileName = "form16_3years.pdf", uploadDate = now - 92 * monthMs, status = "Verified", fileContentPlaceholder = "Form 16 IT Return. Monthly salary deposit INR 68,000. Employer: Tech Mahindra Ltd.")
            db.documentDao().insertDocument(doc1)
            db.documentDao().insertDocument(doc2)
            db.documentDao().insertDocument(doc3)

            // 5. Create Support Ticket
            val ticketId = db.supportTicketDao().insertTicket(
                SupportTicket(
                    id = 1,
                    userId = "demo@nishaemi.com",
                    subject = "EMI Auto-debit Fail Alert",
                    description = "My installment on Samsung Galaxy S24 Slipped. I didn't get salary on time. Can I double-pay next month?",
                    status = "Open",
                    createdDate = now - 1 * 24 * 60 * 60 * 1000L
                )
            )

            db.supportTicketDao().insertMessage(
                TicketMessage(
                    ticketId = ticketId.toInt(),
                    sender = "demo@nishaemi.com",
                    message = "Please let me know if there's any late payment grace period. Thanks!"
                )
            )
            db.supportTicketDao().insertMessage(
                TicketMessage(
                    ticketId = ticketId.toInt(),
                    sender = "Bot",
                    message = "Hello Rahul! NISHA ENTERPRISES offers a 3-day grace period. Late fee is standard 2%. AI recommends paying today via UPI to keep your excellent 785 credit score!"
                )
            )

            // 6. Create Announcement
            db.announcementDao().insertAnnouncement(
                Announcement(
                    title = "Festive Season 0% Smart EMI Offer!",
                    content = "Get 0% interest on Apple and Samsung electronic items with flat downpayment of only 15% using Bajaj Finserv Card. Valid till end of this month!",
                    date = now - 2 * 24 * 60 * 60 * 1000L
                )
            )
            db.announcementDao().insertAnnouncement(
                Announcement(
                    title = "New Customer Support Hotline",
                    content = "We have upgraded our helpline services. You can now chat directly with our regional billing staff Vikram Singh.",
                    date = now - 4 * 24 * 60 * 60 * 1000L
                )
            )
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: EmiRepository? = null

        fun getInstance(context: Context): EmiRepository {
            return INSTANCE ?: synchronized(this) {
                val db = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nisha_enterprises_db"
                ).build()
                val repo = EmiRepository(db)
                INSTANCE = repo
                repo
            }
        }
    }
}
