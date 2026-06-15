package com.codex.llmdashboard.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.time.YearMonth
import java.util.UUID
import java.util.concurrent.TimeUnit

class SiteRepository(context: Context) {
    private val dao = AppDatabase.get(context).siteDao()
    private val keyStore = SecureKeyStore(context)
    private val jsonMediaType = "application/json".toMediaType()
    private val emptyJsonBody = "{}".toRequestBody(jsonMediaType)

    private val api = Retrofit.Builder()
        .baseUrl("https://example.com/")
        .client(
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .callTimeout(45, TimeUnit.SECONDS)
                .build(),
        )
        .addConverterFactory(ScalarsConverterFactory.create())
        .build()
        .create(BalanceApi::class.java)

    val sites: Flow<List<SiteEntity>> = dao.observeSites()
    val results: Flow<List<SiteResultEntity>> = dao.observeResults()
    val accountUsage: Flow<List<AccountUsageEntity>> = dao.observeAccountUsage()

    suspend fun saveSite(draft: SiteDraft) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = draft.id?.let { dao.getSite(it) }
        val site = SiteEntity(
            id = existing?.id ?: draft.id ?: UUID.randomUUID().toString(),
            name = draft.name.trim(),
            apiUrl = draft.apiUrl.trim(),
            method = draft.method,
            balancePath = draft.balancePath.trim(),
            tokensPath = draft.tokensPath.trim(),
            spentPath = draft.spentPath.trim(),
            cacheReadPath = draft.cacheReadPath.trim(),
            rechargeRate = draft.rechargeRate.takeIf { it > 0.0 } ?: existing?.rechargeRate ?: 1.0,
            balanceSource = draft.balanceSource,
            cacheHitRatePath = existing?.cacheHitRatePath.orEmpty(),
            accountProvider = existing?.accountProvider ?: inferProvider(draft.name, draft.apiUrl),
            loginTokenFetchedAt = existing?.loginTokenFetchedAt ?: 0L,
            loginInvalid = existing?.loginInvalid ?: false,
            sortOrder = existing?.sortOrder ?: dao.nextSortOrder(),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        dao.upsertSite(site)
        keyStore.saveApiKey(site.id, draft.apiKey)
    }

    suspend fun deleteSite(siteId: String) = withContext(Dispatchers.IO) {
        dao.getSite(siteId)?.let { site ->
            dao.deleteResult(site.id)
            dao.deleteAccountUsage(site.id)
            dao.deleteSite(site)
            keyStore.deleteApiKey(site.id)
            keyStore.deleteAccountLogin(site.id)
            normalizeSortOrder()
        }
    }

    suspend fun moveSite(fromIndex: Int, toIndex: Int) = withContext(Dispatchers.IO) {
        val sites = dao.getSites().toMutableList()
        if (fromIndex !in sites.indices || toIndex !in sites.indices || fromIndex == toIndex) return@withContext

        val moved = sites.removeAt(fromIndex)
        sites.add(toIndex, moved)
        val now = System.currentTimeMillis()
        sites.forEachIndexed { index, site ->
            dao.updateSortOrder(site.id, index, now)
        }
    }

    suspend fun updateRechargeRate(siteId: String, rechargeRate: Double) = withContext(Dispatchers.IO) {
        if (rechargeRate > 0.0) {
            dao.updateRechargeRate(siteId, rechargeRate, System.currentTimeMillis())
        }
    }

    fun apiKeyFor(siteId: String): String = keyStore.getApiKey(siteId)

    suspend fun autoDetectFields(request: AutoDetectRequest): List<JsonFieldOption> = withContext(Dispatchers.IO) {
        val body = fetchJson(
            apiUrl = request.apiUrl.trim(),
            method = request.method,
            apiKey = request.apiKey.trim(),
        )
        JsonPath.listPrimitiveFields(body)
            .distinctBy { it.path }
            .sortedBy { it.path }
    }

    suspend fun loginAccount(request: AccountLoginRequest) = withContext(Dispatchers.IO) {
        val site = dao.getSite(request.siteId) ?: error("站点不存在")
        when (request.provider) {
            AccountProvider.DEEPSEEK -> error("DeepSeek 需通过浏览器获取 userToken 后粘贴保存")
            AccountProvider.NEW_API -> loginNewApi(site, request.account, request.password)
            AccountProvider.NONE -> error("请选择登录类型")
        }
        refreshAccountUsage(site.id)
    }

    suspend fun saveManualAccountToken(
        siteId: String,
        provider: AccountProvider,
        token: String,
        userId: String? = null,
    ) = withContext(Dispatchers.IO) {
        dao.getSite(siteId) ?: error("站点不存在")
        val cleanedToken = when (provider) {
            AccountProvider.DEEPSEEK -> normalizeDeepSeekToken(token)
            else -> token.trim()
        }
        if (cleanedToken.isBlank()) error("Token 不能为空")
        keyStore.saveAccountToken(siteId, cleanedToken)
        keyStore.saveAccountUserId(siteId, userId.orEmpty().trim())
        dao.updateLoginStatus(
            siteId = siteId,
            provider = provider,
            fetchedAt = System.currentTimeMillis(),
            invalid = false,
            updatedAt = System.currentTimeMillis(),
        )
        refreshAccountUsage(siteId)
    }

    suspend fun saveWebLogin(
        siteId: String,
        provider: AccountProvider,
        token: String?,
        cookie: String?,
        userId: String?,
    ) = withContext(Dispatchers.IO) {
        dao.getSite(siteId) ?: error("站点不存在")
        when (provider) {
            AccountProvider.DEEPSEEK -> {
                val cleanedToken = normalizeDeepSeekToken(token)
                if (cleanedToken.isBlank()) error("未读取到 userToken")
                keyStore.saveAccountToken(siteId, cleanedToken)
                keyStore.saveAccountCookie(siteId, "")
                keyStore.saveAccountUserId(siteId, "")
            }
            AccountProvider.NEW_API -> {
                val cleanedCookie = cookie.orEmpty().trim()
                if (cleanedCookie.isBlank()) error("未读取到 session cookie")
                keyStore.saveAccountCookie(siteId, cleanedCookie)
                keyStore.saveAccountToken(siteId, token.orEmpty().trim())
                keyStore.saveAccountUserId(siteId, userId.orEmpty().trim())
            }
            AccountProvider.NONE -> error("请选择登录类型")
        }
        dao.updateLoginStatus(
            siteId = siteId,
            provider = provider,
            fetchedAt = System.currentTimeMillis(),
            invalid = false,
            updatedAt = System.currentTimeMillis(),
        )
        refreshAccountUsage(siteId)
    }

    suspend fun clearAllLoginInfo() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.getSites().forEach { site ->
            keyStore.deleteAccountLogin(site.id)
            dao.updateLoginStatus(
                siteId = site.id,
                provider = AccountProvider.NONE,
                fetchedAt = 0L,
                invalid = false,
                updatedAt = now,
            )
            dao.deleteAccountUsage(site.id)
        }
    }

    suspend fun refreshAll() = withContext(Dispatchers.IO) {
        val sites = dao.getSites()
        coroutineScope {
            sites.map { site ->
                async { refreshSite(site) }
            }.forEach { it.await() }
        }
    }

    suspend fun refreshSite(siteId: String) = withContext(Dispatchers.IO) {
        val site = dao.getSite(siteId) ?: error("Site not found")
        refreshSite(site)
    }

    suspend fun refreshAccountUsage(siteId: String) = withContext(Dispatchers.IO) {
        val site = dao.getSite(siteId) ?: error("站点不存在")
        when (site.accountProvider) {
            AccountProvider.DEEPSEEK -> refreshDeepSeekUsage(site)
            AccountProvider.NEW_API -> refreshNewApiSelf(site)
            AccountProvider.NONE -> error("当前站点未配置登录能力")
        }
    }

    private suspend fun normalizeSortOrder() {
        val now = System.currentTimeMillis()
        dao.getSites().forEachIndexed { index, site ->
            dao.updateSortOrder(site.id, index, now)
        }
    }

    private suspend fun refreshSite(site: SiteEntity) {
        val fetchedAt = System.currentTimeMillis()
        runCatching {
            val body = fetchJson(
                apiUrl = site.apiUrl,
                method = site.method,
                apiKey = keyStore.getApiKey(site.id),
            )
            val totalTokens = JsonPath.read(body, site.tokensPath)
            val cacheHitRate = calculateCacheHitRate(body, site.cacheReadPath, site.tokensPath)

            val previous = dao.getResult(site.id)
            val fetchedBalance = JsonPath.read(body, site.balancePath)
            val fetchedTokens = totalTokens
            val fetchedSpent = JsonPath.read(body, site.spentPath)
            dao.upsertResult(
                SiteResultEntity(
                    siteId = site.id,
                    balance = mergeBalance(site, fetchedBalance, previous?.balance),
                    usedTokens = fetchedTokens ?: previous?.usedTokens,
                    spentAmount = fetchedSpent ?: previous?.spentAmount,
                    cacheHitRate = cacheHitRate ?: previous?.cacheHitRate,
                    isSuccess = true,
                    errorMessage = null,
                    rawJson = body,
                    fetchedAt = fetchedAt,
                ),
            )
            if (site.accountProvider == AccountProvider.NEW_API && keyStore.getAccountCookie(site.id).isNotBlank()) {
                refreshNewApiSelf(site)
            }
        }.onFailure { throwable ->
            val previous = dao.getResult(site.id)
            dao.upsertResult(
                SiteResultEntity(
                    siteId = site.id,
                    balance = previous?.balance,
                    usedTokens = previous?.usedTokens,
                    spentAmount = previous?.spentAmount,
                    cacheHitRate = previous?.cacheHitRate,
                    isSuccess = false,
                    errorMessage = throwable.message ?: throwable::class.java.simpleName,
                    rawJson = previous?.rawJson,
                    fetchedAt = fetchedAt,
                ),
            )
        }
    }

    private suspend fun fetchJson(
        apiUrl: String,
        method: RequestMethod,
        apiKey: String,
    ): String {
        val authorization = apiKey.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
        val response = when (method) {
            RequestMethod.GET -> api.get(apiUrl, authorization)
            RequestMethod.POST -> api.post(apiUrl, authorization, body = emptyJsonBody)
        }
        return readJsonResponse(response)
    }

    private suspend fun loginNewApi(site: SiteEntity, account: String, password: String) {
        val baseUrl = baseUrlFor(site.apiUrl)
        val payload = JSONObject()
            .put("username", account)
            .put("password", password)
            .toString()
            .toRequestBody(jsonMediaType)
        val headers = mapOf(
            "Accept" to "application/json",
            "Content-Type" to "application/json",
            "User-Agent" to APP_USER_AGENT,
        )
        val response = api.postWithHeaders("$baseUrl/api/user/login", headers, payload)
        val body = readJsonResponse(response)
        val cookie = extractCookieHeader(response)
            ?: error("登录成功但未找到 session cookie")
        val userId = extractFirst(body, NEW_API_USER_ID_PATHS) ?: ""
        keyStore.saveAccountCookie(site.id, cookie)
        keyStore.saveAccountToken(site.id, "")
        keyStore.saveAccountUserId(site.id, userId)
        dao.updateLoginStatus(
            siteId = site.id,
            provider = AccountProvider.NEW_API,
            fetchedAt = System.currentTimeMillis(),
            invalid = false,
            updatedAt = System.currentTimeMillis(),
        )
        refreshNewApiSelf(site.copy(accountProvider = AccountProvider.NEW_API))
    }

    private suspend fun refreshDeepSeekUsage(site: SiteEntity) {
        val token = keyStore.getAccountToken(site.id)
        if (token.isBlank()) error("未登录 DeepSeek")
        if (site.loginTokenFetchedAt > 0L &&
            System.currentTimeMillis() - site.loginTokenFetchedAt >= TimeUnit.DAYS.toMillis(25)
        ) {
            dao.updateLoginInvalid(site.id, true, System.currentTimeMillis())
            error("登录已过期，请重新获取 Token")
        }
        val now = System.currentTimeMillis()
        val headers = mapOf(
            "Accept" to "application/json",
            "Authorization" to "Bearer $token",
            "User-Agent" to APP_USER_AGENT,
        )
        val ym = YearMonth.now()
        runCatching {
            val summary = readJsonResponse(
                api.getWithHeaders(
                    "https://platform.deepseek.com/api/v0/users/get_user_summary",
                    headers,
                ),
            )
            val amount = readJsonResponse(
                api.getWithHeaders(
                    "https://platform.deepseek.com/api/v0/usage/amount?year=${ym.year}&month=${ym.monthValue}",
                    headers,
                ),
            )
            val cost = readJsonResponse(
                api.getWithHeaders(
                    "https://platform.deepseek.com/api/v0/usage/cost?year=${ym.year}&month=${ym.monthValue}",
                    headers,
                ),
            )
            dao.upsertAccountUsage(
                AccountUsageEntity(
                    siteId = site.id,
                    provider = AccountProvider.DEEPSEEK,
                    summaryJson = summary,
                    amountJson = amount,
                    costJson = cost,
                    selfJson = null,
                    isSuccess = true,
                    errorMessage = null,
                    fetchedAt = now,
                ),
            )
            val previous = dao.getResult(site.id)
            val balance = extractFirst(
                summary,
                listOf(
                    "data.biz_data.normal_wallets.0.balance",
                    "data.biz_data.normal_wallets[0].balance",
                    "data.balance",
                    "balance",
                    "data.wallet.balance",
                ),
            )
                ?: previous?.balance
            val tokens = extractFirst(summary, listOf("data.biz_data.monthly_usage"))?.toDoubleOrNull()
                ?: sumNumericFields(
                    amount,
                    listOf(
                        "total_tokens",
                        "input_tokens",
                        "output_tokens",
                        "PROMPT_TOKEN",
                        "PROMPT_CACHE_HIT_TOKEN",
                        "PROMPT_CACHE_MISS_TOKEN",
                        "RESPONSE_TOKEN",
                    ),
                ).takeIf { it > 0.0 }
            val costValue = sumNumericFields(cost, listOf("cost", "actual_cost", "total_cost", "amount")).takeIf { it > 0.0 }
            val cacheHitRate = calculateDeepSeekCacheHitRate(amount) ?: previous?.cacheHitRate
            dao.upsertResult(
                SiteResultEntity(
                    siteId = site.id,
                    balance = balance,
                    usedTokens = tokens?.toLongCleanString() ?: previous?.usedTokens,
                    spentAmount = costValue?.toCleanString() ?: previous?.spentAmount,
                    cacheHitRate = cacheHitRate,
                    isSuccess = true,
                    errorMessage = null,
                    rawJson = summary,
                    fetchedAt = now,
                ),
            )
        }.onFailure { throwable ->
            handleAccountRefreshFailure(site, AccountProvider.DEEPSEEK, throwable, now)
        }
    }

    private suspend fun refreshNewApiSelf(site: SiteEntity) {
        val cookie = keyStore.getAccountCookie(site.id)
        if (cookie.isBlank()) error("未登录账户")
        val userId = keyStore.getAccountUserId(site.id)
        val headers = buildMap {
            put("Accept", "application/json")
            put("Cookie", cookie)
            put("User-Agent", APP_USER_AGENT)
            if (userId.isNotBlank()) put("New-Api-User", userId)
        }
        val now = System.currentTimeMillis()
        runCatching {
            val selfJson = readJsonResponse(api.getWithHeaders("${baseUrlFor(site.apiUrl)}/api/user/self", headers))
            val usageJson = runCatching {
                fetchJson(
                    apiUrl = site.apiUrl,
                    method = site.method,
                    apiKey = keyStore.getApiKey(site.id),
                )
            }.getOrNull()
            dao.upsertAccountUsage(
                AccountUsageEntity(
                    siteId = site.id,
                    provider = AccountProvider.NEW_API,
                    summaryJson = usageJson,
                    amountJson = null,
                    costJson = null,
                    selfJson = selfJson,
                    isSuccess = true,
                    errorMessage = null,
                    fetchedAt = now,
                ),
            )
            val previous = dao.getResult(site.id)
            val loginBalance = extractFirst(selfJson, listOf("data.quota", "quota"))
            val usedQuota = extractFirst(selfJson, listOf("data.used_quota", "used_quota"))
            val usageTokens = usageJson?.let { extractFirst(it, listOf(site.tokensPath, "data.total_used", "usage.total.total_tokens", "total_tokens")) }
            val usageSpent = usageJson?.let { JsonPath.read(it, site.spentPath) }
            val usageCacheHitRate = usageJson?.let { calculateCacheHitRate(it, site.cacheReadPath, site.tokensPath) }
            dao.upsertResult(
                SiteResultEntity(
                    siteId = site.id,
                    balance = if (site.balanceSource == BalanceSource.ACCOUNT_LOGIN) {
                        loginBalance ?: previous?.balance
                    } else {
                        usageJson?.let { JsonPath.read(it, site.balancePath) } ?: loginBalance ?: previous?.balance
                    },
                    usedTokens = usageTokens ?: previous?.usedTokens,
                    spentAmount = usageSpent ?: usedQuota ?: previous?.spentAmount,
                    cacheHitRate = usageCacheHitRate ?: previous?.cacheHitRate,
                    isSuccess = true,
                    errorMessage = null,
                    rawJson = usageJson ?: selfJson,
                    fetchedAt = now,
                ),
            )
        }.onFailure { throwable ->
            handleAccountRefreshFailure(site, AccountProvider.NEW_API, throwable, now)
        }
    }

    private suspend fun handleAccountRefreshFailure(
        site: SiteEntity,
        provider: AccountProvider,
        throwable: Throwable,
        fetchedAt: Long,
    ) {
        val message = throwable.message ?: throwable::class.java.simpleName
        if (message.contains("401")) {
            dao.updateLoginInvalid(site.id, true, System.currentTimeMillis())
        }
        val previous = dao.getAccountUsage(site.id)
        dao.upsertAccountUsage(
            AccountUsageEntity(
                siteId = site.id,
                provider = provider,
                summaryJson = previous?.summaryJson,
                amountJson = previous?.amountJson,
                costJson = previous?.costJson,
                selfJson = previous?.selfJson,
                isSuccess = false,
                errorMessage = if (message.contains("401")) "登录已过期，请重新获取 Token" else message,
                fetchedAt = fetchedAt,
            ),
        )
    }

    private fun inferProvider(name: String, apiUrl: String): AccountProvider {
        val lower = "$name $apiUrl".lowercase()
        return when {
            lower.contains("deepseek") -> AccountProvider.DEEPSEEK
            lower.contains("wangcai") || lower.contains("new api") || lower.contains("one api") -> AccountProvider.NEW_API
            else -> AccountProvider.NONE
        }
    }

    private fun baseUrlFor(apiUrl: String): String {
        val trimmed = apiUrl.trim().removeSuffix("/")
        val schemeEnd = trimmed.indexOf("://")
        if (schemeEnd < 0) return trimmed
        val pathStart = trimmed.indexOf('/', startIndex = schemeEnd + 3)
        return if (pathStart < 0) trimmed else trimmed.substring(0, pathStart)
    }

    private fun calculateCacheHitRate(
        json: String,
        cacheReadPath: String,
        tokensPath: String,
    ): String? {
        val cacheReadTokens = JsonPath.readNumber(json, cacheReadPath) ?: return null
        val totalTokens = JsonPath.readNumber(json, tokensPath) ?: return null
        if (totalTokens <= 0.0) return null
        return (cacheReadTokens / totalTokens * 100.0).toString()
    }

    private fun mergeBalance(site: SiteEntity, apiBalance: String?, previousBalance: String?): String? =
        if (site.balanceSource == BalanceSource.ACCOUNT_LOGIN) previousBalance ?: apiBalance else apiBalance ?: previousBalance

    private fun calculateDeepSeekCacheHitRate(json: String): String? {
        val cacheHit = sumDeepSeekUsageByType(json, "PROMPT_CACHE_HIT_TOKEN")
        val cacheMiss = sumDeepSeekUsageByType(json, "PROMPT_CACHE_MISS_TOKEN")
        val denominator = cacheHit + cacheMiss
        return if (denominator > 0.0) (cacheHit / denominator * 100.0).toString() else null
    }

    private fun normalizeDeepSeekToken(rawToken: String?): String {
        val trimmed = rawToken.orEmpty().trim()
        if (trimmed.isBlank()) return ""
        val parsed = runCatching { parseJsonValue(trimmed) }.getOrNull()
        findTokenValue(parsed)?.let { return it }
        return trimmed
    }

    private fun parseJsonValue(raw: String): Any? {
        val first = raw.trim().firstOrNull() ?: return null
        return when (first) {
            '[' -> JSONArray(raw)
            '{' -> JSONObject(raw)
            else -> null
        }
    }

    private fun findTokenValue(value: Any?): String? {
        return when (value) {
            is JSONObject -> {
                value.optString("token").trim().takeIf { it.isNotBlank() }?.let { return it }
                value.optString("value").trim().takeIf { it.isNotBlank() }?.let { return it }
                val keys = value.keys()
                while (keys.hasNext()) {
                    findTokenValue(value.opt(keys.next()))?.let { return it }
                }
                null
            }
            is JSONArray -> {
                for (index in 0 until value.length()) {
                    findTokenValue(value.opt(index))?.let { return it }
                }
                null
            }
            is String -> {
                val nested = value.trim()
                if (nested.startsWith("{") || nested.startsWith("[")) {
                    findTokenValue(parseJsonValue(nested))
                } else {
                    null
                }
            }
            else -> null
        }
    }

    private fun sumDeepSeekUsageByType(json: String, type: String): Double = runCatching {
        val root: Any = when (json.trim().firstOrNull()) {
            '[' -> JSONArray(json)
            else -> JSONObject(json)
        }
        sumDeepSeekUsageByType(root, type)
    }.getOrDefault(0.0)

    private fun sumDeepSeekUsageByType(value: Any?, type: String): Double {
        return when (value) {
            null, JSONObject.NULL -> 0.0
            is JSONArray -> {
                var total = 0.0
                for (index in 0 until value.length()) {
                    total += sumDeepSeekUsageByType(value.opt(index), type)
                }
                total
            }
            is JSONObject -> {
                if (value.optString("type").equals(type, ignoreCase = true)) {
                    deepSeekUsageAmount(value)
                } else {
                    var total = 0.0
                    val keys = value.keys()
                    while (keys.hasNext()) {
                        total += sumDeepSeekUsageByType(value.opt(keys.next()), type)
                    }
                    total
                }
            }
            else -> 0.0
        }
    }

    private fun deepSeekUsageAmount(value: JSONObject): Double {
        val candidates = listOf("tokens", "token", "amount", "usage", "value", "count", "total", "total_tokens")
        candidates.forEach { key ->
            if (value.has(key)) {
                value.optDoubleOrNull(key)?.let { return it }
            }
        }
        var total = 0.0
        val keys = value.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key.equals("type", ignoreCase = true) || key.contains("time", ignoreCase = true)) continue
            total += value.optDoubleOrNull(key) ?: 0.0
        }
        return total
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? {
        val raw = opt(key) ?: return null
        return when (raw) {
            is Number -> raw.toDouble()
            is String -> raw.replace(",", "").toDoubleOrNull()
            else -> null
        }
    }

    private suspend fun readJsonResponse(response: Response<okhttp3.ResponseBody>): String {
        val body = response.body()?.string().orEmpty()
        if (!response.isSuccessful) {
            val errorBody = response.errorBody()?.string().orEmpty()
            error("HTTP ${response.code()} ${response.message()} ${errorBody.ifBlank { body }}".trim())
        }
        if (body.isBlank()) error("接口返回为空")
        return body
    }

    private fun extractCookieHeader(response: Response<okhttp3.ResponseBody>): String? {
        val setCookies = response.headers().values("Set-Cookie")
        if (setCookies.isEmpty()) return null
        val cookiePairs = setCookies.mapNotNull { header ->
            header.substringBefore(';').trim().takeIf { it.contains('=') }
        }
        val sessionCookie = cookiePairs.firstOrNull { pair ->
            val name = pair.substringBefore('=').lowercase()
            name == "session" || name.contains("session")
        }
        return (sessionCookie ?: cookiePairs.firstOrNull())?.let { primary ->
            val merged = cookiePairs.distinct()
            if (merged.size <= 1) primary else merged.joinToString("; ")
        }
    }

    private fun extractFirst(json: String, paths: List<String>): String? {
        paths.forEach { path ->
            JsonPath.read(json, path)?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return null
    }

    private fun sumNumericFields(json: String, fieldNames: List<String>): Double =
        JsonPath.listPrimitiveFields(json)
            .filter { option ->
                val last = option.path.substringAfterLast('.')
                fieldNames.any { last == it }
            }
            .sumOf { it.value.toDoubleOrNull() ?: 0.0 }

    private fun Double.toCleanString(): String =
        if (this % 1.0 == 0.0) toLong().toString() else toString()

    private fun Double.toLongCleanString(): String = toLong().toString()

    private companion object {
        const val APP_USER_AGENT = "LLMTokenDashboard/1.0.0 Android"

        val NEW_API_USER_ID_PATHS = listOf(
            "data.id",
            "data.user.id",
            "data.user_id",
            "user_id",
            "id",
        )
    }
}
