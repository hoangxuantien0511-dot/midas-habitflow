package com.midas.habitflow.ads

class AdAttemptFailure(val stage: String, val errorCode: String? = null) : Exception(errorCode ?: stage)

object AdWaterfall {
    suspend fun <T> load(
        unitIds: List<String>,
        attempt: suspend (unitId: String, index: Int) -> Result<T>,
    ): Result<T> {
        var last: Throwable = AdAttemptFailure("load", "no_units")
        for ((index, unitId) in unitIds.withIndex()) {
            val result = attempt(unitId, index)
            if (result.isSuccess) return result
            last = result.exceptionOrNull() ?: last
        }
        return Result.failure(last)
    }
}
