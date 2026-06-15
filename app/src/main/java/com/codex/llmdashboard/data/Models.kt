package com.codex.llmdashboard.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

enum class RequestMethod {
    GET,
    POST,
}

enum class AccountProvider {
    NONE,
    DEEPSEEK,
    NEW_API,
}

enum class BalanceSource {
    API_KEY,
    ACCOUNT_LOGIN,
}

@Entity(tableName = "sites")
data class SiteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val apiUrl: String,
    val method: RequestMethod,
    val balancePath: String,
    val tokensPath: String,
    val spentPath: String,
    val cacheReadPath: String,
    val rechargeRate: Double,
    val balanceSource: BalanceSource,
    val cacheHitRatePath: String,
    val accountProvider: AccountProvider,
    val loginTokenFetchedAt: Long,
    val loginInvalid: Boolean,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "site_results",
    foreignKeys = [
        ForeignKey(
            entity = SiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["siteId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("siteId")],
)
data class SiteResultEntity(
    @PrimaryKey val siteId: String,
    val balance: String?,
    val usedTokens: String?,
    val spentAmount: String?,
    val cacheHitRate: String?,
    val isSuccess: Boolean,
    val errorMessage: String?,
    val rawJson: String?,
    val fetchedAt: Long,
)

@Entity(
    tableName = "account_usage",
    foreignKeys = [
        ForeignKey(
            entity = SiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["siteId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("siteId")],
)
data class AccountUsageEntity(
    @PrimaryKey val siteId: String,
    val provider: AccountProvider,
    val summaryJson: String?,
    val amountJson: String?,
    val costJson: String?,
    val selfJson: String?,
    val isSuccess: Boolean,
    val errorMessage: String?,
    val fetchedAt: Long,
)

data class SiteDraft(
    val id: String? = null,
    val name: String,
    val apiUrl: String,
    val apiKey: String,
    val method: RequestMethod,
    val balancePath: String,
    val tokensPath: String,
    val spentPath: String,
    val cacheReadPath: String,
    val rechargeRate: Double,
    val balanceSource: BalanceSource,
)

data class AutoDetectRequest(
    val apiUrl: String,
    val apiKey: String,
    val method: RequestMethod,
)

data class JsonFieldOption(
    val path: String,
    val value: String,
)

data class AccountLoginRequest(
    val siteId: String,
    val provider: AccountProvider,
    val account: String,
    val password: String,
)

data class LoginStatusUi(
    val label: String,
    val isLoggedIn: Boolean,
    val shouldRenew: Boolean,
    val isExpired: Boolean,
)
