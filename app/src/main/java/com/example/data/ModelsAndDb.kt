package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// --- 1. ENTITIES ---

@Entity(tableName = "users")
data class User(
    @PrimaryKey val id: String, // email or username
    val fullName: String,
    val phone: String,
    val role: String, // "User", "Admin", "Agent"
    val rewardPoints: Int = 100,
    val referralCode: String,
    val creditScore: Int = 720
)

@Entity(tableName = "loans")
data class Loan(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: String,
    val productName: String,
    val category: String, // "Mobile", "Laptop", "TV", "AC", "Washing Machine"
    val price: Double,
    val downPayment: Double,
    val interestRate: Double,
    val tenureMonths: Int,
    val processingFee: Double,
    val status: String, // "Active", "Closed", "Pending Approval"
    val startDate: Long = System.currentTimeMillis()
)

@Entity(tableName = "emi_payments")
data class EmiPayment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val loanId: Int,
    val installmentNo: Int,
    val amount: Double,
    val dueDate: Long,
    val actualPaymentDate: Long? = null,
    val status: String, // "Success", "Pending", "Upcoming", "Overdue", "Bounce"
    val transactionRef: String? = null,
    val paymentMode: String? = null // "UPI", "Bajaj Finserv", "QR Code", "Cash"
)

@Entity(tableName = "documents")
data class Document(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: String,
    val documentType: String, // "Aadhaar", "PAN", "Income Proof", "Address Proof", "Agreement"
    val fileName: String,
    val uploadDate: Long = System.currentTimeMillis(),
    val status: String = "Verified", // "Verified", "Pending"
    val fileContentPlaceholder: String // simulated content
)

@Entity(tableName = "support_tickets")
data class SupportTicket(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: String,
    val subject: String,
    val description: String,
    val status: String = "Open", // "Open", "In Progress", "Resolved"
    val createdDate: Long = System.currentTimeMillis()
)

@Entity(tableName = "ticket_messages")
data class TicketMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val ticketId: Int,
    val sender: String, // userId or "Admin" or "Bot"
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "announcements")
data class Announcement(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val date: Long = System.currentTimeMillis()
)

// --- 2. DAOS ---

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :userId")
    suspend fun getUserById(userId: String): User?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Query("SELECT * FROM users")
    fun getAllUsers(): Flow<List<User>>

    @Query("UPDATE users SET rewardPoints = rewardPoints + :points WHERE id = :userId")
    suspend fun addRewardPoints(userId: String, points: Int)
}

@Dao
interface LoanDao {
    @Query("SELECT * FROM loans WHERE userId = :userId")
    fun getLoansForUser(userId: String): Flow<List<Loan>>

    @Query("SELECT * FROM loans")
    fun getAllLoans(): Flow<List<Loan>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoan(loan: Loan): Long

    @Query("UPDATE loans SET status = :status WHERE id = :loanId")
    suspend fun updateLoanStatus(loanId: Int, status: String)

    @Query("SELECT * FROM loans WHERE id = :id")
    suspend fun getLoanById(id: Int): Loan?
}

@Dao
interface EmiPaymentDao {
    @Query("SELECT * FROM emi_payments WHERE loanId = :loanId")
    fun getPaymentsForLoan(loanId: Int): Flow<List<EmiPayment>>

    @Query("SELECT * FROM emi_payments")
    fun getAllPayments(): Flow<List<EmiPayment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<EmiPayment>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updatePayment(payment: EmiPayment)

    @Query("SELECT * FROM emi_payments WHERE id = :paymentId")
    suspend fun getPaymentById(paymentId: Int): EmiPayment?
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents WHERE userId = :userId")
    fun getDocumentsForUser(userId: String): Flow<List<Document>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: Document)
}

@Dao
interface SupportTicketDao {
    @Query("SELECT * FROM support_tickets WHERE userId = :userId ORDER BY createdDate DESC")
    fun getTicketsForUser(userId: String): Flow<List<SupportTicket>>

    @Query("SELECT * FROM support_tickets ORDER BY createdDate DESC")
    fun getAllTickets(): Flow<List<SupportTicket>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTicket(ticket: SupportTicket): Long

    @Query("UPDATE support_tickets SET status = :status WHERE id = :ticketId")
    suspend fun updateTicketStatus(ticketId: Int, status: String)

    @Query("SELECT * FROM ticket_messages WHERE ticketId = :ticketId ORDER BY timestamp ASC")
    fun getMessagesForTicket(ticketId: Int): Flow<List<TicketMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: TicketMessage)
}

@Dao
interface AnnouncementDao {
    @Query("SELECT * FROM announcements ORDER BY date DESC")
    fun getAllAnnouncements(): Flow<List<Announcement>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: Announcement)
}

// --- 3. DATABASE ---

@Database(
    entities = [
        User::class,
        Loan::class,
        EmiPayment::class,
        Document::class,
        SupportTicket::class,
        TicketMessage::class,
        Announcement::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun loanDao(): LoanDao
    abstract fun emiPaymentDao(): EmiPaymentDao
    abstract fun documentDao(): DocumentDao
    abstract fun supportTicketDao(): SupportTicketDao
    abstract fun announcementDao(): AnnouncementDao
}
