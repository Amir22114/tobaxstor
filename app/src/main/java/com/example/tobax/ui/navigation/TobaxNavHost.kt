package com.example.tobax.ui.navigation

import android.widget.Toast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.tobax.core.notification.NotificationSection
import com.example.tobax.ui.account.AccountScreen
import com.example.tobax.ui.cheques.ChequesInstallmentsScreen
import com.example.tobax.ui.notification.NotificationScreen
import com.example.tobax.ui.auth.login.LoginScreen
import com.example.tobax.ui.auth.onboarding.OnboardingScreen
import com.example.tobax.ui.auth.otp.OtpScreen
import com.example.tobax.ui.auth.splash.SplashDestination
import com.example.tobax.ui.auth.splash.SplashScreen
import com.example.tobax.ui.components.TobaxFloatingBottomBar
import com.example.tobax.ui.components.TobaxNavItem
import com.example.tobax.ui.customers.detail.CustomerDetailScreen
import com.example.tobax.ui.customers.form.CustomerFormScreen
import com.example.tobax.ui.customers.list.CustomerListScreen
import com.example.tobax.ui.finance.CategoriesScreen
import com.example.tobax.ui.finance.ExpenseFormScreen
import com.example.tobax.ui.finance.ExpensesScreen
import com.example.tobax.ui.finance.FinanceReportsScreen
import com.example.tobax.ui.home.AllFeaturesScreen
import com.example.tobax.ui.home.AppFeature
import com.example.tobax.ui.home.HomeScreen
import com.example.tobax.ui.products.form.ProductFormScreen
import com.example.tobax.ui.products.list.ProductListScreen
import com.example.tobax.ui.sales.customer.CustomerPickerScreen
import com.example.tobax.ui.sales.exchange.ExchangeScreen
import com.example.tobax.ui.sales.invoice.InvoiceScreen
import com.example.tobax.ui.sales.invoice.InvoicesScreen
import com.example.tobax.ui.sales.invoice.ProformaScreen
import com.example.tobax.ui.sales.payment.PaymentScreen
import com.example.tobax.ui.sales.pos.PosScreen
import com.example.tobax.ui.sales.returns.ReturnScreen
import com.example.tobax.ui.sales.scanner.ScannerScreen
import com.example.tobax.ui.suppliers.PurchaseScreen
import com.example.tobax.ui.suppliers.SupplierListScreen
import com.example.tobax.ui.theme.Tobax

private const val ROUTE_NOTIFICATIONS = "notifications"

@Composable
fun TobaxNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val context = LocalContext.current

    // وقتی منوی کشویی صفحه‌ی کالاها باز است، نوار پایین مخفی می‌شود
    var productsDrawerOpen by remember { mutableStateOf(false) }

    val showComingSoon: () -> Unit = {
        Toast.makeText(context, "این بخش به‌زودی اضافه می‌شود.", Toast.LENGTH_SHORT).show()
    }

    // هدایت به بخش فروش؛ اگر در پشته موجود باشد به آن پوپ می‌شود تا صفحات رویی بسته شوند
    val navigateToSales: () -> Unit = {
        val popped = navController.popBackStack(Routes.SALES, false)
        if (!popped) {
            navController.navigateToTab(Routes.SALES)
        }
    }

    // باز کردن هر بخش از صفحه اصلی و صفحه «بیشتر»
    val openFeature: (AppFeature) -> Unit = { feature ->
        when (feature) {
            AppFeature.NEW_SALE -> navigateToSales()
            AppFeature.INVOICES -> navController.navigate(Routes.invoices())
            AppFeature.SCAN_PRODUCT -> {
                // بعد از اسکن، بازگشت به صفحه فروش انجام می‌شود
                navigateToSales()
                navController.navigate(Routes.SCANNER)
            }
            AppFeature.ADD_PRODUCT -> navController.navigate(Routes.productForm())
            AppFeature.PRODUCTS -> navController.navigateToTab(Routes.PRODUCTS)
            AppFeature.PEOPLE -> navController.navigateToTab(Routes.CUSTOMERS)
            AppFeature.SUPPLIERS -> navController.navigate(Routes.SUPPLIERS)
            AppFeature.ADD_EXPENSE -> navController.navigate(Routes.EXPENSES)
            AppFeature.REPORTS -> navController.navigate(Routes.FINANCE_REPORTS)
            AppFeature.CHEQUES -> navController.navigate(Routes.CHEQUES)
        }
    }

    val navItems = remember {
        MainTab.entries.map { tab ->
            TobaxNavItem(
                route = tab.route,
                label = tab.label,
                icon = tab.icon,
                isCenter = tab == MainTab.Sales
            )
        }
    }
    val showBottomBar = MainTab.entries.any { it.route == currentRoute } &&
            !(currentRoute == Routes.PRODUCTS && productsDrawerOpen)

    Scaffold(
        containerColor = Tobax.colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        // نوار پایین روی صفحه قرار می‌گیرد و جای جداگانه نمی‌گیرد
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.SPLASH,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(Routes.SPLASH) {
                    SplashScreen(
                        onNavigate = { destination ->
                            val route = when (destination) {
                                SplashDestination.Home -> Routes.HOME
                                SplashDestination.Login -> Routes.LOGIN
                                SplashDestination.Onboarding -> Routes.ONBOARDING
                            }
                            navController.navigate(route) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Routes.ONBOARDING) {
                    OnboardingScreen(
                        onFinished = {
                            navController.navigate(Routes.LOGIN) {
                                popUpTo(Routes.ONBOARDING) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Routes.LOGIN) {
                    LoginScreen(
                        onNavigateToOtp = { phone ->
                            navController.navigate(Routes.otp(phone))
                        }
                    )
                }
                composable(
                    route = Routes.OTP,
                    arguments = listOf(
                        navArgument(Routes.ARG_PHONE) { type = NavType.StringType }
                    )
                ) {
                    OtpScreen(
                        onVerified = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.LOGIN) { inclusive = true }
                            }
                        }
                    )
                }

                // تب‌های اصلی
                composable(Routes.HOME) {
                    HomeScreen(
                        onNewSale = navigateToSales,
                        onFeatureClick = openFeature,
                        onAllFeatures = { navController.navigateToTab(Routes.MORE) },
                        onSearch = { navController.navigateToTab(Routes.PRODUCTS) },
                        onNotifications = { navController.navigate(ROUTE_NOTIFICATIONS) },
                        onOpenCheques = { openFeature(AppFeature.CHEQUES) }
                    )
                }
                composable(Routes.PRODUCTS) {
                    // فضای نوار پایین داخل خود صفحه اعمال می‌شود تا منوی کشویی تمام‌صفحه باشد
                    ProductListScreen(
                        onAddProduct = { navController.navigate(Routes.productForm()) },
                        onEditProduct = { id -> navController.navigate(Routes.productForm(productId = id)) },
                        onDrawerOpenChange = { open -> productsDrawerOpen = open }
                    )
                }
                composable(Routes.SALES) {
                    Box(Modifier.aboveBottomBar()) {
                        PosScreen(
                            onCheckout = { navController.navigate(Routes.PAYMENT) },
                            onScan = { navController.navigate(Routes.SCANNER) },
                            onSelectCustomer = { navController.navigate(Routes.CUSTOMER_PICKER) },
                            // بعد از ساخت پیش‌فاکتور، تب پیش‌فاکتورهای لیست فاکتورها باز می‌شود
                            onProformaCreated = {
                                navController.navigate(Routes.invoices(Routes.TAB_PROFORMAS))
                            }
                        )
                    }
                }
                composable(Routes.CUSTOMERS) {
                    Box(Modifier.aboveBottomBar()) {
                        CustomerListScreen(
                            onAddCustomer = { navController.navigate(Routes.CUSTOMER_FORM) },
                            onOpenCustomer = { id -> navController.navigate(Routes.customerDetail(id)) }
                        )
                    }
                }
                composable(Routes.MORE) {
                    AllFeaturesScreen(
                        onFeatureClick = openFeature,
                        onOpenAccount = { navController.navigate(Routes.ACCOUNT) }
                    )
                }

                composable(
                    route = Routes.PRODUCT_FORM,
                    arguments = listOf(
                        navArgument(Routes.ARG_PRODUCT_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument(Routes.ARG_BARCODE) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) {
                    ProductFormScreen(
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                composable(Routes.CUSTOMER_FORM) {
                    CustomerFormScreen(
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Routes.CUSTOMER_DETAIL,
                    arguments = listOf(
                        navArgument(Routes.ARG_CUSTOMER_ID) { type = NavType.StringType }
                    )
                ) {
                    CustomerDetailScreen(
                        onBack = { navController.popBackStack() },
                        onOpenInvoice = { saleId -> navController.navigate(Routes.invoice(saleId)) },
                        onStartSale = navigateToSales
                    )
                }

                composable(Routes.SCANNER) {
                    ScannerScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.CUSTOMER_PICKER) {
                    CustomerPickerScreen(
                        onBack = { navController.popBackStack() },
                        onDone = { navController.popBackStack() },
                        onAddCustomer = { navController.navigate(Routes.CUSTOMER_FORM) }
                    )
                }

                // بعد از ثبت پرداخت، فاکتور نهایی باز می‌شود و با زدن فلش برگشت به بخش فروش برمی‌گردد
                composable(Routes.PAYMENT) {
                    PaymentScreen(
                        onBack = { navController.popBackStack() },
                        onSaleCreated = { saleId ->
                            navController.navigate(Routes.invoice(saleId)) {
                                popUpTo(Routes.PAYMENT) { inclusive = true }
                            }
                        }
                    )
                }

                // لیست فاکتورها و پیش‌فاکتورها (از بخش «بیشتر» یا بعد از ساخت پیش‌فاکتور باز می‌شود)
                composable(
                    route = Routes.INVOICES,
                    arguments = listOf(
                        navArgument(Routes.ARG_TAB) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) {
                    InvoicesScreen(
                        onBack = { navController.popBackStack() },
                        onOpenInvoice = { saleId -> navController.navigate(Routes.invoice(saleId)) },
                        onOpenProforma = { id -> navController.navigate(Routes.proforma(id)) }
                    )
                }

                // جزئیات پیش‌فاکتور؛ تبدیل به فاکتور اصلی و حذف
                composable(
                    route = Routes.PROFORMA,
                    arguments = listOf(
                        navArgument(Routes.ARG_PROFORMA_ID) { type = NavType.StringType }
                    )
                ) {
                    ProformaScreen(
                        onBack = { navController.popBackStack() },
                        onOpenInvoice = { saleId ->
                            navController.navigate(Routes.invoice(saleId)) {
                                popUpTo(Routes.PROFORMA) { inclusive = true }
                            }
                        },
                        onDeleted = { navController.popBackStack() }
                    )
                }

                // جزئیات فاکتور؛ دکمه‌ی ویرایش: تعویض، مرجوعی، ابطال کامل
                composable(
                    route = Routes.INVOICE,
                    arguments = listOf(
                        navArgument(Routes.ARG_SALE_ID) { type = NavType.StringType }
                    )
                ) {
                    InvoiceScreen(
                        onBack = { navController.popBackStack() },
                        onNewSale = navigateToSales,
                        onReturn = { saleId -> navController.navigate(Routes.invoiceReturn(saleId)) },
                        onExchange = { saleId -> navController.navigate(Routes.invoiceExchange(saleId)) }
                    )
                }
                composable(
                    route = Routes.INVOICE_RETURN,
                    arguments = listOf(
                        navArgument(Routes.ARG_SALE_ID) { type = NavType.StringType }
                    )
                ) {
                    ReturnScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Routes.INVOICE_EXCHANGE,
                    arguments = listOf(
                        navArgument(Routes.ARG_SALE_ID) { type = NavType.StringType }
                    )
                ) {
                    ExchangeScreen(
                        onBack = { navController.popBackStack() },
                        onSuccess = { newSaleId ->
                            navController.navigate(Routes.invoice(newSaleId)) {
                                popUpTo(Routes.INVOICE) { inclusive = true }
                            }
                        }
                    )
                }

                // تأمین‌کنندگان و خرید
                composable(Routes.SUPPLIERS) {
                    SupplierListScreen(
                        onBack = { navController.popBackStack() },
                        onNewPurchase = { supplierId ->
                            navController.navigate(Routes.purchaseNew(supplierId))
                        },
                        onOpenCheques = { navController.navigate(Routes.CHEQUES) }
                    )
                }
                composable(
                    route = Routes.PURCHASE_NEW,
                    arguments = listOf(
                        navArgument(Routes.ARG_SUPPLIER_ID) {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) {
                    PurchaseScreen(
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                // هزینه‌ها و درآمدها
                composable(Routes.EXPENSES) {
                    ExpensesScreen(
                        onBack = { navController.popBackStack() },
                        onAdd = { navController.navigate(Routes.expenseForm()) },
                        onEdit = { id -> navController.navigate(Routes.expenseForm(id)) },
                        onCategories = { navController.navigate(Routes.EXPENSE_CATEGORIES) },
                        onReports = { navController.navigate(Routes.FINANCE_REPORTS) }
                    )
                }
                composable(
                    route = Routes.EXPENSE_FORM,
                    arguments = listOf(
                        navArgument(Routes.ARG_ENTRY_ID) { type = NavType.LongType }
                    )
                ) {
                    ExpenseFormScreen(
                        onBack = { navController.popBackStack() },
                        onDone = { navController.popBackStack() }
                    )
                }
                composable(Routes.EXPENSE_CATEGORIES) {
                    CategoriesScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.FINANCE_REPORTS) {
                    FinanceReportsScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.CHEQUES) {
                    ChequesInstallmentsScreen(
                        onBack = { navController.popBackStack() }
                    )
                }

                // همه اعلان‌ها
                composable(ROUTE_NOTIFICATIONS) {
                    NotificationScreen(
                        onBack = { navController.popBackStack() },
                        onNotificationClick = { item ->
                            when (item.section) {
                                NotificationSection.INVENTORY -> openFeature(AppFeature.PRODUCTS)
                                NotificationSection.PEOPLE -> openFeature(AppFeature.PEOPLE)
                                NotificationSection.SALES -> openFeature(AppFeature.REPORTS)
                                NotificationSection.CHEQUES,
                                NotificationSection.INSTALLMENTS -> openFeature(AppFeature.CHEQUES)
                                NotificationSection.SYSTEM -> showComingSoon()
                            }
                        }
                    )
                }

                composable(Routes.ACCOUNT) {
                    AccountScreen(
                        onBack = { navController.popBackStack() },
                        onLoggedOut = {
                            navController.navigate(Routes.LOGIN) {
                                popUpTo(Routes.HOME) { inclusive = true }
                            }
                        }
                    )
                }
            }

            if (showBottomBar) {
                TobaxFloatingBottomBar(
                    items = navItems,
                    selectedRoute = currentRoute,
                    onSelect = { route -> navController.navigateToTab(route) },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

private fun Modifier.aboveBottomBar(): Modifier =
    this
        .fillMaxSize()
        .padding(bottom = 84.dp)
        .navigationBarsPadding()