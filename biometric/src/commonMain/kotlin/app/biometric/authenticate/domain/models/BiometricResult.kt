package app.biometric.authenticate.domain.models

sealed interface BiometricResult<out T> {
    data class Success<T>(
        val data: T
    ) : BiometricResult<T>

    data object Canceled : BiometricResult<Nothing>

    data class Failed(
        val code: Int = -1,
        val reason: String? = null
    ) : BiometricResult<Nothing>

    fun getOrNull(): T? =
        when (this) {
            is Success -> this.data
            else -> null
        }

    suspend fun onSuccess(action: suspend (T) -> Unit): BiometricResult<T> =
        when (this) {
            is Success -> {
                action(this.data)
                this
            }

            else -> this
        }

    suspend fun onFailure(action: suspend (code: Int, reason: String?) -> Unit): BiometricResult<T> =
        when (this) {
            is Failed -> {
                action(this.code, this.reason)
                this
            }

            is Canceled -> {
                action(-1, "User canceled")
                this
            }

            else -> this
        }

    val isSuccess: Boolean get() = this is Success
    val isFailure: Boolean get() = this is Failed || this is Canceled
    val isCanceled: Boolean get() = this is Canceled
}

inline fun <T> BiometricResult<T>.fold(
    onSuccess: (T) -> Unit,
    onFailure: (code: Int, reason: String?) -> Unit
) {
    when (this) {
        is BiometricResult.Success -> onSuccess(this.data)
        is BiometricResult.Failed -> onFailure(this.code, this.reason)
        BiometricResult.Canceled -> onFailure(-1, "User canceled")
    }
}

object BiometricResults {
    fun <T> success(data: T): BiometricResult<T> = BiometricResult.Success(data)

    fun <T> failed(
        code: Int = -1,
        reason: String? = null
    ): BiometricResult<T> = BiometricResult.Failed(code, reason)

    fun <T> canceled(): BiometricResult<T> = BiometricResult.Canceled
}
