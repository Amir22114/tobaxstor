package com.example.tobax.di

import com.example.tobax.data.repository.ChequeRepositoryImpl
import com.example.tobax.data.repository.InstallmentRepositoryImpl
import com.example.tobax.domain.repository.ChequeRepository
import com.example.tobax.domain.repository.InstallmentRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ChequesModule {

    @Binds
    @Singleton
    abstract fun bindChequeRepository(impl: ChequeRepositoryImpl): ChequeRepository

    @Binds
    @Singleton
    abstract fun bindInstallmentRepository(impl: InstallmentRepositoryImpl): InstallmentRepository
}
