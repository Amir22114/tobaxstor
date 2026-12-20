package com.example.tobax.di

import com.example.tobax.data.remote.AccountApi
import com.example.tobax.data.remote.FakeAccountApi
import com.example.tobax.data.repository.AccountRepositoryImpl
import com.example.tobax.domain.repository.AccountRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AccountModule {

    @Binds
    @Singleton
    abstract fun bindAccountApi(impl: FakeAccountApi): AccountApi

    @Binds
    @Singleton
    abstract fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository
}