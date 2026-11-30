package com.example.myapplication

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myapplication.databinding.ActivityMainBinding
import com.example.myapplication.databinding.DialogAddWishBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var wishAdapter: WishAdapter

    private val allWishes = mutableListOf<WishItem>()
    private var currentHolidayFilter: String = "Всі"

    private val decimalFormat = DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.getDefault()))

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                startWishReminderService()
            } else {
                Snackbar.make(binding.root, R.string.permission_required_msg, Snackbar.LENGTH_LONG).show()
            }
        }

    private val availableIcons = listOf(
        R.drawable.ic_gift,
        R.drawable.ic_smartphone,
        R.drawable.ic_laptop,
        R.drawable.ic_headphones,
        R.drawable.ic_gamepad,
        R.drawable.ic_book,
        R.drawable.ic_watch,
        R.drawable.ic_sweater,
        R.drawable.ic_camera,
        R.drawable.ic_flight,
        R.drawable.ic_cake,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWindowInsets()
        initSampleData()
        setupRecyclerView()
        setupFilterChips()
        setupNotificationActions()
        setupFab()
        updateUI()
    }

    private fun setupNotificationActions() {
        binding.toolbar.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_service_reminder -> {
                    checkPermissionAndStartReminder()
                    true
                }
                R.id.action_notify_now -> {
                    checkPermissionAndShowInstant()
                    true
                }
                else -> false
            }
        }

        binding.btnScheduleReminder.setOnClickListener {
            checkPermissionAndStartReminder()
        }
    }

    private fun checkPermissionAndStartReminder() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startWishReminderService()
        } else {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun checkPermissionAndShowInstant() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            WishNotificationService.showInstant(this)
        } else {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun startWishReminderService() {
        WishNotificationService.startServiceReminder(this, delaySeconds = 10)
        Snackbar.make(
            binding.root,
            R.string.service_started_msg,
            Snackbar.LENGTH_LONG
        ).show()
    }

    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.appBarLayout.setPadding(0, systemBars.top, 0, 0)
            binding.fabAddWish.setPadding(0, 0, 0, 0)
            insets
        }
    }

    private fun initSampleData() {
        allWishes.addAll(
            listOf(
                WishItem(
                    title = "Sony PlayStation 5 Slim",
                    description = "Для веселих ігрових вечорів на свята разом із друзями",
                    price = 21990.0,
                    holiday = "🎄 Новий Рік",
                    iconResId = R.drawable.ic_gamepad
                ),
                WishItem(
                    title = "Навушники з шумозаглушенням",
                    description = "Бездротові навушники для якісного звуку, навчання та музики",
                    price = 6800.0,
                    holiday = "🎂 День Народження",
                    iconResId = R.drawable.ic_headphones
                ),
                WishItem(
                    title = "Теплий вовняний светр",
                    description = "Затишний різдвяний светр зі святковим зимовим візерунком",
                    price = 1950.0,
                    holiday = "🎄 Новий Рік",
                    iconResId = R.drawable.ic_sweater
                ),
                WishItem(
                    title = "Книга \"Чиста архітектура\"",
                    description = "Роберт Мартін — обов'язкова книга для прокачки інженерних навичок",
                    price = 750.0,
                    holiday = "✨ Різдво",
                    iconResId = R.drawable.ic_book
                ),
                WishItem(
                    title = "Смарт-годинник",
                    description = "Для моніторингу активності, тренувань, сну та швидких сповіщень",
                    price = 8400.0,
                    holiday = "🎂 День Народження",
                    iconResId = R.drawable.ic_watch
                ),
                WishItem(
                    title = "Зимова подорож у гори",
                    description = "Вікенд у Карпатах на лижах та відпочинок біля каміна",
                    price = 9500.0,
                    holiday = "🎄 Новий Рік",
                    iconResId = R.drawable.ic_flight
                )
            )
        )
    }

    private fun setupRecyclerView() {
        wishAdapter = WishAdapter(
            onItemClick = { wish ->
                toggleWishFulfilled(wish)
            },
            onItemDelete = { wish, _ ->
                confirmDeleteWish(wish)
            },
        )

        binding.rvWishes.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = wishAdapter
        }
    }

    private fun setupFilterChips() {
        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            currentHolidayFilter = when {
                checkedIds.contains(R.id.filterNewYear) -> "Новий Рік"
                checkedIds.contains(R.id.filterBirthday) -> "День Народження"
                checkedIds.contains(R.id.filterChristmas) -> "Різдво"
                checkedIds.contains(R.id.filterOther) -> "Інше"
                else -> "Всі"
            }
            updateUI()
        }
    }

    private fun setupFab() {
        binding.fabAddWish.setOnClickListener {
            showAddWishBottomSheet()
        }
    }

    private fun getFilteredWishes(): List<WishItem> {
        return if (currentHolidayFilter == "Всі") {
            allWishes
        } else {
            allWishes.filter { it.holiday.contains(currentHolidayFilter, ignoreCase = true) }
        }
    }

    private fun updateUI() {
        val filtered = getFilteredWishes()
        wishAdapter.submitList(filtered.map { it.copy() })

        // Show/hide empty state
        if (filtered.isEmpty()) {
            binding.layoutEmptyState.visibility = View.VISIBLE
            binding.rvWishes.visibility = View.GONE
        } else {
            binding.layoutEmptyState.visibility = View.GONE
            binding.rvWishes.visibility = View.VISIBLE
        }

        // Summary Card statistics
        val totalCount = filtered.size
        val totalCost = filtered.sumOf { it.price }

        binding.tvTotalCost.text = getString(R.string.price_format, decimalFormat.format(totalCost))
        binding.tvTotalWishes.text = getString(R.string.total_wishes, totalCount)
    }

    private fun toggleWishFulfilled(wish: WishItem) {
        wish.isFulfilled = !wish.isFulfilled
        updateUI()

        val message = if (wish.isFulfilled) {
            "🎉 Бажання \"${wish.title}\" відмічено як здійснене!"
        } else {
            "Бажання \"${wish.title}\" повернуто в очікування 🎁"
        }
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }

    private fun confirmDeleteWish(wish: WishItem) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.confirm_delete_title)
            .setMessage(getString(R.string.confirm_delete_msg, wish.title))
            .setNegativeButton(R.string.btn_cancel, null)
            .setPositiveButton(R.string.btn_delete) { _, _ ->
                val removedIndex = allWishes.indexOf(wish)
                if (removedIndex != -1) {
                    allWishes.removeAt(removedIndex)
                    updateUI()

                    Snackbar.make(binding.root, "Видалено \"${wish.title}\"", Snackbar.LENGTH_LONG)
                        .setAction("Скасувати") {
                            allWishes.add(removedIndex, wish)
                            updateUI()
                        }
                        .show()
                }
            }
            .show()
    }

    private fun showAddWishBottomSheet() {
        val bottomSheetDialog = BottomSheetDialog(this)
        val dialogBinding = DialogAddWishBinding.inflate(layoutInflater)
        bottomSheetDialog.setContentView(dialogBinding.root)

        var selectedIconRes = availableIcons.first()
        val iconViews = mutableListOf<ImageView>()

        // Populate Icon Picker
        availableIcons.forEachIndexed { index, iconRes ->
            val iconView = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(130, 130).apply {
                    setMargins(10, 8, 10, 8)
                }
                setPadding(26, 26, 26, 26)
                setImageResource(iconRes)
                background = ContextCompat.getDrawable(this@MainActivity, R.drawable.bg_icon_container)

                if (index == 0) {
                    alpha = 1.0f
                    backgroundTintList = ContextCompat.getColorStateList(this@MainActivity, R.color.primary_container)
                } else {
                    alpha = 0.6f
                }

                setOnClickListener {
                    selectedIconRes = iconRes
                    iconViews.forEach { v ->
                        v.alpha = 0.6f
                        v.backgroundTintList = null
                    }
                    alpha = 1.0f
                    backgroundTintList = ContextCompat.getColorStateList(this@MainActivity, R.color.primary_container)
                }
            }
            iconViews.add(iconView)
            dialogBinding.layoutIconsPicker.addView(iconView)
        }

        // Cancel button
        dialogBinding.btnCancel.setOnClickListener {
            bottomSheetDialog.dismiss()
        }

        // Save button
        dialogBinding.btnSave.setOnClickListener {
            val title = dialogBinding.etTitle.text?.toString()?.trim() ?: ""
            val description = dialogBinding.etDescription.text?.toString()?.trim() ?: ""
            val priceStr = dialogBinding.etPrice.text?.toString()?.trim() ?: ""

            var hasError = false

            if (title.isEmpty()) {
                dialogBinding.tilTitle.error = getString(R.string.field_required)
                hasError = true
            } else {
                dialogBinding.tilTitle.error = null
            }

            if (description.isEmpty()) {
                dialogBinding.tilDescription.error = getString(R.string.field_required)
                hasError = true
            } else {
                dialogBinding.tilDescription.error = null
            }

            val price = priceStr.toDoubleOrNull()
            if (price == null || price <= 0) {
                dialogBinding.tilPrice.error = getString(R.string.invalid_price)
                hasError = true
            } else {
                dialogBinding.tilPrice.error = null
            }

            if (hasError) return@setOnClickListener

            val holiday = when (dialogBinding.chipGroupHoliday.checkedChipId) {
                R.id.chipBirthday -> "🎂 День Народження"
                R.id.chipChristmas -> "✨ Різдво"
                R.id.chipOther -> "🎁 Інше"
                else -> "🎄 Новий Рік"
            }

            val newWish = WishItem(
                title = title,
                description = description,
                price = price!!,
                holiday = holiday,
                iconResId = selectedIconRes
            )

            allWishes.add(0, newWish)
            updateUI()
            binding.rvWishes.scrollToPosition(0)

            bottomSheetDialog.dismiss()
            Snackbar.make(binding.root, "Бажання \"$title\" успішно додано! ✨", Snackbar.LENGTH_SHORT).show()
        }

        bottomSheetDialog.show()
    }
}
