package com.example.tobax.di

import com.example.tobax.data.repository.InMemoryCartRepository
import com.example.tobax.data.repository.SaleRepositoryImpl
import com.example.tobax.domain.repository.CartRepository
import com.example.tobax.domain.repository.SaleRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SalesModule {

    @Binds
    @Singleton
    abstract fun bindCartRepository(impl: InMemoryCartRepository): CartRepository

    @Binds
    @Singleton
    abstract fun bindSaleRepository(impl: SaleRepositoryImpl): SaleRepository
}