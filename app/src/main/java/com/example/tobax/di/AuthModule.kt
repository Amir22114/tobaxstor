package com.example.tobax.di

import com.example.tobax.data.local.SessionRepositoryImpl
import com.example.tobax.data.remote.AuthApi
import com.example.tobax.data.remote.FakeAuthApi
import com.example.tobax.data.repository.AuthRepositoryImpl
import com.example.tobax.domain.repository.AuthRepository
import com.example.tobax.domain.repository.SessionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AuthModule {

    @Binds
    @Singleton
    abstract fun bindAuthApi(impl: FakeAuthApi): AuthApi

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindSessionRepository(impl: SessionRepositoryImpl): SessionRepository
}