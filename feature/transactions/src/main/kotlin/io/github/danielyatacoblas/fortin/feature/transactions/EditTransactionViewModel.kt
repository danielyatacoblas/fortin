package io.github.danielyatacoblas.fortin.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.danielyatacoblas.fortin.core.ai.AiService
import io.github.danielyatacoblas.fortin.core.ai.CategorizationInput
import io.github.danielyatacoblas.fortin.core.ai.CategorySuggestion
import io.github.danielyatacoblas.fortin.core.data.repository.TransactionRepository
import io.github.danielyatacoblas.fortin.core.model.CategorizedBy
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.TimeSource
import io.github.danielyatacoblas.fortin.core.model.Transaction
import io.github.danielyatacoblas.fortin.core.model.TransactionSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

data class EditUiState(
    val isNew: Boolean = true,
    val amountText: String = "",
    val merchant: String = "",
    val note: String = "",
    val categoryId: String? = null,
    val suggestion: CategorySuggestion? = null,
    val userPickedCategory: Boolean = false,
    val suggesting: Boolean = false,
    val occurredAt: Instant? = null,
    val error: String? = null,
) {
    val amount: Money? get() = Money.parse(amountText)
    val canSave: Boolean get() = (amount?.minor ?: 0) > 0 && (categoryId ?: suggestion?.categoryId) != null
}

sealed interface EditIntent {
    data class Key(val key: Char) : EditIntent
    data object Backspace : EditIntent
    data class MerchantChanged(val value: String) : EditIntent
    data class NoteChanged(val value: String) : EditIntent
    data class PickCategory(val categoryId: String) : EditIntent
    data object Save : EditIntent
}

sealed interface EditEffect {
    data object Saved : EditEffect
}

@HiltViewModel(assistedFactory = EditTransactionViewModel.Factory::class)
class EditTransactionViewModel @AssistedInject constructor(
    @Assisted private val transactionId: Long?,
    @Assisted private val fromWidget: Boolean,
    private val repository: TransactionRepository,
    private val ai: AiService,
    private val time: TimeSource,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(transactionId: Long?, fromWidget: Boolean): EditTransactionViewModel
    }

    private val mutableState = MutableStateFlow(EditUiState(isNew = transactionId == null))
    val state: StateFlow<EditUiState> = mutableState.asStateFlow()

    private val effects = Channel<EditEffect>(Channel.BUFFERED)
    val effect = effects.receiveAsFlow()

    private var existing: Transaction? = null
    private var suggestJob: Job? = null

    init {
        if (transactionId != null) {
            viewModelScope.launch {
                existing = repository.get(transactionId)
                existing?.let { tx ->
                    mutableState.value = EditUiState(
                        isNew = false,
                        amountText = tx.amount.toDecimal().toPlainString(),
                        merchant = tx.merchant,
                        note = tx.note,
                        categoryId = tx.categoryId,
                        userPickedCategory = true,
                        occurredAt = tx.occurredAt,
                    )
                }
            }
        }
    }

    fun onIntent(intent: EditIntent) {
        when (intent) {
            is EditIntent.Key -> appendKey(intent.key)

            EditIntent.Backspace -> mutableState.update { it.copy(amountText = it.amountText.dropLast(1)) }

            is EditIntent.MerchantChanged -> {
                mutableState.update { it.copy(merchant = intent.value.take(MAX_TEXT)) }
                scheduleSuggestion()
            }

            is EditIntent.NoteChanged -> {
                mutableState.update { it.copy(note = intent.value.take(MAX_TEXT)) }
                scheduleSuggestion()
            }

            is EditIntent.PickCategory -> mutableState.update {
                it.copy(
                    categoryId = intent.categoryId,
                    userPickedCategory = true,
                )
            }

            EditIntent.Save -> save()
        }
    }

    private fun appendKey(key: Char) = mutableState.update { s ->
        val candidate = when {
            key == '.' && s.amountText.isEmpty() -> "0."
            key == '.' && '.' in s.amountText -> s.amountText
            key == '0' && s.amountText == "0" -> s.amountText
            s.amountText == "0" && key.isDigit() -> key.toString()
            else -> s.amountText + key
        }
        // Reject keys that would make the amount invalid (3 decimals, overflow...).
        if (candidate.length > MAX_AMOUNT_CHARS || (Money.parse(candidate) == null && !candidate.endsWith('.'))) {
            s
        } else {
            s.copy(amountText = candidate, error = null)
        }
    }

    /** Live suggestion while typing, debounced so Nano is not called on every key. */
    private fun scheduleSuggestion() {
        suggestJob?.cancel()
        suggestJob = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            val s = mutableState.value
            if (s.merchant.isBlank() && s.note.isBlank()) return@launch
            mutableState.update { it.copy(suggesting = true) }
            val suggestion = ai.categorize(CategorizationInput(s.merchant, s.note, s.amount))
            mutableState.update {
                it.copy(
                    suggestion = suggestion,
                    suggesting = false,
                    categoryId = if (it.userPickedCategory) it.categoryId else suggestion.categoryId,
                )
            }
        }
    }

    private fun save() {
        val s = mutableState.value
        val amount = s.amount
        if (amount == null || amount.minor <= 0) {
            mutableState.update { it.copy(error = "Ingresa un monto mayor a cero") }
            return
        }
        val finalCategory = s.categoryId ?: s.suggestion?.categoryId ?: return
        suggestJob?.cancel()
        viewModelScope.launch {
            val suggestion = s.suggestion
            val kept = suggestion?.takeIf { it.categoryId == finalCategory }
            repository.save(buildTransaction(s, amount, finalCategory, kept))
            if (suggestion != null) ai.recordCategorization(suggestion, finalCategory)
            if (shouldLearn(s, kept)) ai.learnCorrection(s.merchant, finalCategory)
            effects.send(EditEffect.Saved)
        }
    }

    private fun buildTransaction(
        s: EditUiState,
        amount: Money,
        category: String,
        kept: CategorySuggestion?,
    ): Transaction {
        val base = existing ?: Transaction(
            amount = amount,
            occurredAt = time.now(),
            merchant = "",
            categoryId = category,
            source = if (fromWidget) TransactionSource.WIDGET else TransactionSource.MANUAL,
        )
        return base.copy(
            amount = amount,
            merchant = s.merchant.trim(),
            note = s.note.trim(),
            categoryId = category,
            categorizedBy = kept?.categorizedBy ?: CategorizedBy.USER,
            confidence = kept?.confidence ?: 1f,
        )
    }

    /** The user overrode the engine (or re-categorized an old expense): learn merchant -> category. */
    private fun shouldLearn(s: EditUiState, kept: CategorySuggestion?): Boolean {
        val categoryWasChosen = s.suggestion != null || existing != null
        return s.merchant.isNotBlank() && kept == null && categoryWasChosen
    }

    private companion object {
        const val MAX_TEXT = 80
        const val MAX_AMOUNT_CHARS = 12
        const val DEBOUNCE_MS = 400L
    }
}
