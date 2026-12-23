package com.midas.habitflow.data.firebase

import com.midas.habitflow.domain.model.AppFlags
import com.midas.habitflow.domain.repository.FeatureFlagRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

class LocalFeatureFlagRepository @Inject constructor() : FeatureFlagRepository {
    private val state = MutableStateFlow(AppFlags.defaults)
    override val flags: Flow<AppFlags> = state.asStateFlow()

    override suspend fun initialize() = Unit

    override suspend fun refresh(): Result<Unit> = Result.success(Unit)

    fun override(flags: AppFlags) {
        state.value = flags
    }
}
