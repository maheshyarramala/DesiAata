package com.example.data.billing.di

import com.example.data.billing.LocalClientPurchaseVerifier
import com.example.data.billing.OfflineEntitlementRepository
import com.example.data.billing.PlayBillingRepository
import com.example.domain.monetization.BillingRepository
import com.example.domain.monetization.PlayEntitlementRepository
import com.example.domain.monetization.PurchaseVerifier
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class BillingDataModule {

    @Binds
    @Singleton
    abstract fun bindPlayEntitlementRepository(
        impl: OfflineEntitlementRepository
    ): PlayEntitlementRepository

    @Binds
    @Singleton
    abstract fun bindBillingRepository(
        impl: PlayBillingRepository
    ): BillingRepository

    @Binds
    @Singleton
    abstract fun bindPurchaseVerifier(
        impl: LocalClientPurchaseVerifier
    ): PurchaseVerifier
}
