package com.example.tobax.ui.customers.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tobax.core.util.FormatUtils
import com.example.tobax.domain.model.RemovalOutcome
import com.example.tobax.domain.model.Cheque
import com.example.tobax.domain.model.ChequeType
import com.example.tobax.domain.model.Customer
import com.example.tobax.domain.model.CustomerInvoice
import com.example.tobax.domain.model.InstallmentPlan
import com.example.tobax.domain.model.SaleLine
import com.example.tobax.domain.repository.CartRepository
import com.example.tobax.domain.repository.ChequeRepository
import com.example.tobax.domain.repository.CustomerAdminRepository
import com.example.tobax.domain.repository.CustomerRepository
import com.example.tobax.domain.repository.InstallmentRepository
import com.example.tobax.domain.repository.SessionRepository
import com.example.tobax.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditFormState(
    val isEditing: Boolean = false,
    val editName: String = "",
    val editPhone: String = ""
)

@HiltViewModel
class CustomerDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val customerRepository: CustomerRepository,
    private val customerAdminRepository: CustomerAdminRepository,
    private val cartRepository: CartRepository,
    chequeRepository: ChequeRepository,
    installmentRepository: InstallmentRepository,
    sessionRepository: SessionRepository
) : ViewModel() {

    private val customerId: String = checkNotNull(savedStateHandle[Routes.ARG_CUSTOMER_ID])

    private val sectionState = MutableStateFlow(CustomerSection.OVERVIEW)
    private val editState = MutableStateFlow(EditFormState())
    private val editError = MutableStateFlow<String?>(null)
    private val actionMessage = MutableStateFlow<String?>(null)

    data class BaseInfo(
        val customer: Customer?,
        val invoices: List<CustomerInvoice>,
        val debt: Long,
        val userName: String
    )

    val state: StateFlow<CustomerDetailUiState> = combine(
        customerRepository.observeCustomer(customerId),
        customerRepository.observeInvoices(customerId),
        customerAdminRepository.observeDebt(customerId),
        sessionRepository.session
    ) { customer, invoices, debt, session ->
        BaseInfo(customer, invoices, debt, session?.userName.orEmpty())
    }.combine(
        chequeRepository.observeCheques(ChequeType.RECEIVED)
    ) { base, received ->
        Pair(base, received)
    }.combine(
        chequeRepository.observeCheques(ChequeType.GIVEN)
    ) { (base, received), given ->
        Triple(base, received, given)
    }.combine(
        installmentRepository.observePlans()
    ) { (base, received, given), plans ->
        val customer = base.customer
        val invoices = base.invoices
        val debt = base.debt
        val custName = customer?.name.orEmpty()
        val custPhone = customer?.phone.orEmpty()
        val filteredCheques = (received as List<Cheque> + given as List<Cheque>).filter { ch ->
            (custName.isNotBlank() && ch.personName.contains(custName, ignoreCase = true)) ||
                    (custPhone.isNotBlank() && ch.personName.contains(custPhone))
        }
        val filteredPlans = (plans as List<InstallmentPlan>).filter { pl ->
            (custName.isNotBlank() && pl.title.contains(custName, ignoreCase = true)) ||
                    (custPhone.isNotBlank() && pl.title.contains(custPhone))
        }
        CustomerDetailUiState(
            isLoading = false,
            customer = customer,
            invoices = invoices,
            debt = debt,
            cheques = filteredCheques,
            installmentPlans = filteredPlans,
            userName = base.userName
        )
    }.combine(
        combine(editState, editError, actionMessage, sectionState) { form, err, msg, section ->
            data class Quad(val form: EditFormState, val err: String?, val msg: String?, val section: CustomerSection)
            Quad(form, err, msg, section)
        }
    ) { baseState, quad ->
        baseState.copy(
            isEditing = quad.form.isEditing,
            editName = quad.form.editName,
            editPhone = quad.form.editPhone,
            editError = quad.err,
            actionMessage = quad.msg,
            currentSection = quad.section
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CustomerDetailUiState()
    )

    fun setSection(section: CustomerSection) {
        sectionState.value = section
    }

    /**
     * اقلام فاکتورهای انتخاب‌شده را می‌خواند و به [onLoaded] می‌دهد (کلید: saleId).
     * اگر خواندن یک فاکتور خطا بدهد، برای همان فاکتور لیست خالی برمی‌گردد و پیام بدون اقلام ساخته می‌شود.
     */
    fun loadInvoiceLines(
        saleIds: List<String>,
        onLoaded: (Map<String, List<SaleLine>>) -> Unit
    ) {
        viewModelScope.launch {
            val result = saleIds.associateWith { id ->
                runCatching { customerRepository.getInvoiceLines(id) }.getOrDefault(emptyList())
            }
            onLoaded(result)
        }
    }

    fun onStartSale(customer: Customer? = null) {
        val target = customer ?: state.value.customer
        target?.let { cartRepository.setCustomer(it) }
    }

    fun onStartEdit() {
        val cust = state.value.customer ?: return
        editError.value = null
        editState.value = EditFormState(
            isEditing = true,
            editName = cust.name,
            editPhone = cust.phone.orEmpty()
        )
    }

    fun onEditNameChange(name: String) {
        editError.value = null
        editState.update { it.copy(editName = name) }
    }

    fun onEditPhoneChange(phone: String) {
        editError.value = null
        val digits = FormatUtils.digitsOnly(phone, 11)
        editState.update { it.copy(editPhone = digits) }
    }

    fun onDismissEdit() {
        editState.update { it.copy(isEditing = false) }
        editError.value = null
    }

    fun onSaveEdit() {
        val form = editState.value
        viewModelScope.launch {
            val result = customerAdminRepository.updateCustomer(customerId, form.editName, form.editPhone)
            result.onSuccess {
                editState.update { it.copy(isEditing = false) }
                editError.value = null
            }.onFailure { e ->
                editError.value = e.message ?: "خطا در ویرایش مشتری"
            }
        }
    }

    fun onDeleteCustomer(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val result = customerAdminRepository.removeCustomer(customerId)
            result.onSuccess { outcome ->
                val msg = when (outcome) {
                    RemovalOutcome.Deleted -> "مشتری حذف شد"
                    RemovalOutcome.Archived -> "این مشتری فاکتور دارد؛ آرشیو شد"
                }
                actionMessage.value = msg
                onDeleted()
            }.onFailure { e ->
                actionMessage.value = e.message ?: "خطا در حذف مشتری"
            }
        }
    }

    fun onDismissActionMessage() {
        actionMessage.value = null
    }
}