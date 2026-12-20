package com.example.core.monetization.di

import com.example.core.monetization.AdService
import com.example.core.monetization.Bundle1NoOpAdService
import com.example.core.monetization.Bundle1UnavailablePurchaseRepository
import com.example.core.monetization.EntitlementRepository
import com.example.core.monetization.LocalPlanCatalogSubscriptionRepository
import com.example.core.monetization.OfflineFreeEntitlementRepository
import com.example.core.monetization.PurchaseRepository
import com.example.core.monetization.SubscriptionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MonetizationModule {

    @Binds
    @Singleton
    abstract fun bindAdService(impl: Bundle1NoOpAdService): AdService

    @Binds
    @Singleton
    abstract fun bindSubscriptionRepository(
        impl: LocalPlanCatalogSubscriptionRepository
    ): SubscriptionRepository

    @Binds
    @Singleton
    abstract fun bindPurchaseRepository(
        impl: Bundle1UnavailablePurchaseRepository
    ): PurchaseRepository

    @Binds
    @Singleton
    abstract fun bindEntitlementRepository(
        impl: OfflineFreeEntitlementRepository
    ): EntitlementRepository
}
