package com.example.tobax.ui.cheques

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.domain.model.Cheque
import com.example.tobax.domain.model.ChequeStatus
import com.example.tobax.domain.model.ChequeType
import com.example.tobax.domain.model.InstallmentItem
import com.example.tobax.domain.model.InstallmentPlan
import com.example.tobax.domain.model.InstallmentType
import com.example.tobax.domain.repository.ChequeRepository
import com.example.tobax.domain.repository.InstallmentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class ChequesInstallmentsViewModel @Inject constructor(
    private val chequeRepository: ChequeRepository,
    private val installmentRepository: InstallmentRepository
) : ViewModel() {

    val receivedCheques: StateFlow<List<Cheque>> = chequeRepository.observeCheques(ChequeType.RECEIVED)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val givenCheques: StateFlow<List<Cheque>> = chequeRepository.observeCheques(ChequeType.GIVEN)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val installmentPlans: StateFlow<List<InstallmentPlan>> = installmentRepository.observePlans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveCheque(cheque: Cheque) {
        viewModelScope.launch {
            chequeRepository.saveCheque(cheque)
        }
    }

    fun deleteCheque(id: Long) {
        viewModelScope.launch {
            chequeRepository.deleteCheque(id)
        }
    }

    fun updateChequeStatus(id: Long, status: ChequeStatus) {
        viewModelScope.launch {
            chequeRepository.updateStatus(id, status)
        }
    }

    fun saveInstallmentPlan(
        title: String,
        totalAmount: Long,
        numberOfInstallments: Int,
        startDateMillis: Long,
        note: String,
        type: InstallmentType = InstallmentType.CUSTOMER
    ) {
        viewModelScope.launch {
            if (numberOfInstallments <= 0 || totalAmount <= 0) return@launch
            val baseAmount = totalAmount / numberOfInstallments
            val remainder = totalAmount % numberOfInstallments

            val items = mutableListOf<InstallmentItem>()
            val calendar = Calendar.getInstance().apply { timeInMillis = startDateMillis }

            for (i in 1..numberOfInstallments) {
                // قسط اول مبلغ پایه + باقیمانده (در صورت وجود)، بقیه اقساط مبلغ پایه
                val amount = if (i == 1) baseAmount + remainder else baseAmount
                items.add(
                    InstallmentItem(
                        installmentNumber = i,
                        amount = amount,
                        dueDateMillis = calendar.timeInMillis,
                        isPaid = false
                    )
                )
                // افزودن یک ماه برای قسط بعدی
                calendar.add(Calendar.MONTH, 1)
            }

            val plan = InstallmentPlan(
                title = title,
                totalAmount = totalAmount,
                numberOfInstallments = numberOfInstallments,
                startDateMillis = startDateMillis,
                note = note,
                type = type
            )
            installmentRepository.savePlanWithItems(plan, items)
        }
    }

    fun deleteInstallmentPlan(id: Long) {
        viewModelScope.launch {
            installmentRepository.deletePlan(id)
        }
    }

    fun updateInstallmentPaid(itemId: Long, isPaid: Boolean) {
        viewModelScope.launch {
            val paidDate = if (isPaid) System.currentTimeMillis() else null
            installmentRepository.updateItemPaid(itemId, isPaid, paidDate)
        }
    }

    fun addInstallmentItem(planId: Long, amount: Long, dueDateMillis: Long) {
        viewModelScope.launch {
            val plan = installmentRepository.getPlan(planId) ?: return@launch
            val newItems = plan.items + InstallmentItem(
                planId = planId,
                installmentNumber = plan.items.size + 1,
                amount = amount,
                dueDateMillis = dueDateMillis,
                isPaid = false
            )
            val updatedPlan = plan.copy(
                totalAmount = plan.totalAmount + amount,
                numberOfInstallments = newItems.size
            )
            installmentRepository.savePlanWithItems(updatedPlan, newItems)
        }
    }
}
