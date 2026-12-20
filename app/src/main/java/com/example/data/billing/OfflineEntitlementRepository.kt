package com.example.data.billing

import com.example.core.common.IoDispatcher
import com.example.core.datastore.PreferencesDataSource
import com.example.domain.monetization.BoardTheme
import com.example.domain.monetization.CachedEntitlement
import com.example.domain.monetization.EntitlementSnapshot
import com.example.domain.monetization.EntitlementState
import com.example.domain.monetization.EntitlementStateResolver
import com.example.domain.monetization.PlayEntitlementRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineEntitlementRepository @Inject constructor(
    private val preferencesDataSource: PreferencesDataSource,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : PlayEntitlementRepository {

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private val _isBillingReachable = MutableStateFlow(false)
    override val isBillingReachable: StateFlow<Boolean> = _isBillingReachable.asStateFlow()

    private val _entitlement = MutableStateFlow(EntitlementSnapshot())
    override val entitlement: StateFlow<EntitlementSnapshot> = _entitlement.asStateFlow()

    init {
        scope.launch {
            preferencesDataSource.cachedEntitlement.collect { cached ->
                _entitlement.value = EntitlementStateResolver.resolve(
                    cached = cached,
                    nowEpochMs = System.currentTimeMillis(),
                    billingReachable = _isBillingReachable.value
                )
            }
        }
    }

    override suspend fun refreshFromCache(nowEpochMs: Long) {
        val cached = preferencesDataSource.getCachedEntitlement()
        _entitlement.value = EntitlementStateResolver.resolve(
            cached = cached,
            nowEpochMs = nowEpochMs,
            billingReachable = _isBillingReachable.value
        )
    }

    override suspend fun updateFromPlayPurchase(
        state: EntitlementState,
        productId: String?,
        expiryEpochMs: Long,
        autoRenewing: Boolean,
        pendingAcknowledgement: Boolean,
        nowEpochMs: Long
    ): EntitlementSnapshot {
        val existing = preferencesDataSource.getCachedEntitlement()
        val updated = existing.copy(
            state = state,
            productId = if (state == EntitlementState.FREE) null else productId,
            lastVerifiedEpochMs = nowEpochMs,
            expiryEpochMs = if (state == EntitlementState.FREE) 0L else expiryEpochMs,
            autoRenewing = if (state == EntitlementState.FREE) false else autoRenewing,
            pendingAcknowledgement = if (state == EntitlementState.FREE) false else pendingAcknowledgement
        )
        preferencesDataSource.saveCachedEntitlement(updated)
        val resolved = EntitlementStateResolver.resolve(
            cached = updated,
            nowEpochMs = nowEpochMs,
            billingReachable = _isBillingReachable.value
        )
        _entitlement.value = resolved
        return resolved
    }

    override suspend fun setBillingReachable(reachable: Boolean, nowEpochMs: Long) {
        _isBillingReachable.value = reachable
        refreshFromCache(nowEpochMs)
    }

    override suspend fun selectBoardTheme(theme: BoardTheme) {
        preferencesDataSource.saveSelectedBoardTheme(theme.storageKey)
        refreshFromCache()
    }

    override suspend fun grantTemporaryThemeUnlock(
        theme: BoardTheme,
        durationMs: Long,
        nowEpochMs: Long
    ) {
        if (theme.isFree) return
        val expiry = nowEpochMs + durationMs.coerceAtLeast(0L)
        preferencesDataSource.saveTemporaryThemeUnlock(theme.storageKey, expiry)
        preferencesDataSource.saveSelectedBoardTheme(theme.storageKey)
        refreshFromCache(nowEpochMs)
    }
}
