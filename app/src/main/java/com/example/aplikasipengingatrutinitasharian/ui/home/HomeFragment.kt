package com.example.aplikasipengingatrutinitasharian.ui.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.aplikasipengingatrutinitasharian.R
import com.example.aplikasipengingatrutinitasharian.databinding.FragmentHomeBinding
import com.example.aplikasipengingatrutinitasharian.util.UiState
import com.example.aplikasipengingatrutinitasharian.util.ViewModelFactory
import com.google.android.material.chip.Chip
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels {
        ViewModelFactory.getInstance(requireContext())
    }

    private lateinit var habitAdapter: HabitAdapter

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Izin diproses */ }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requestNotificationPermissionIfNeeded()
        setupDateHeader()
        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun setupDateHeader() {
        val formatter = DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", Locale("id", "ID"))
        binding.tvTodayDate.text = LocalDate.now().format(formatter)
    }

    private fun setupRecyclerView() {
        habitAdapter = HabitAdapter(
            onToggleCheck = { habitId ->
                viewModel.toggleHabitCompletion(habitId)
            },
            onItemClick = { habitId ->
                val action = HomeFragmentDirections
                    .actionHomeFragmentToDetailHabitFragment(habitId)
                findNavController().navigate(action)
            }
        )
        binding.rvHabits.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = habitAdapter
        }
    }

    private fun setupListeners() {
        binding.fabAddHabit.setOnClickListener {
            val action = HomeFragmentDirections
                .actionHomeFragmentToAddEditHabitFragment(-1)
            findNavController().navigate(action)
        }

        binding.btnRefreshQuote.setOnClickListener {
            viewModel.loadDailyQuote()
        }

        binding.btnRetryLoad.setOnClickListener {
            viewModel.observeHabits()
        }

        binding.switchDarkMode.setOnClickListener {
            viewModel.setDarkMode(binding.switchDarkMode.isChecked)
        }

        binding.chipGroupFilter.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedId)
            if (chip != null) {
                viewModel.setFilter(chip.text.toString())
            }
        }
    }

    private fun observeViewModel() {
        viewModel.filteredHabitsState.observe(viewLifecycleOwner) { state ->
            binding.progressBarLoading.visibility = View.GONE
            binding.layoutEmptyState.visibility = View.GONE
            binding.layoutErrorState.visibility = View.GONE
            binding.rvHabits.visibility = View.GONE

            when (state) {
                is UiState.Loading -> {
                    binding.progressBarLoading.visibility = View.VISIBLE
                }
                is UiState.Empty -> {
                    binding.layoutEmptyState.visibility = View.VISIBLE
                    val currentFilter = viewModel.selectedFilter.value ?: "Semua"
                    if (currentFilter == "Semua") {
                        binding.tvEmptyTitle.text = "Belum Ada Kebiasaan"
                        binding.tvEmptySubtitle.text = "Tekan tombol + di pojok kanan bawah untuk menambahkan kebiasaan harian pertama Anda."
                    } else {
                        binding.tvEmptyTitle.text = "Tidak Ada Kebiasaan ($currentFilter)"
                        binding.tvEmptySubtitle.text = "Belum ada data kebiasaan yang cocok dengan filter ini."
                    }
                }
                is UiState.Error -> {
                    binding.layoutErrorState.visibility = View.VISIBLE
                    binding.tvErrorMessage.text = state.message
                }
                is UiState.Success -> {
                    binding.rvHabits.visibility = View.VISIBLE
                    habitAdapter.submitList(state.data)
                }
            }
        }

        viewModel.progressSummary.observe(viewLifecycleOwner) { (done, total) ->
            binding.tvProgressSummary.text = "$done dari $total kebiasaan selesai"
            val percent = if (total > 0) (done * 100) / total else 0
            binding.tvProgressPercent.text = "$percent%"
            binding.progressBarDaily.setProgressCompat(percent, true)
        }

        viewModel.dailyQuote.observe(viewLifecycleOwner) { quote ->
            binding.tvQuoteText.text = "“${quote.content}”"
            binding.tvQuoteAuthor.text = "— ${quote.author}"
        }

        viewModel.isDarkMode?.observe(viewLifecycleOwner) { isDark ->
            if (binding.switchDarkMode.isChecked != isDark) {
                binding.switchDarkMode.isChecked = isDark
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}