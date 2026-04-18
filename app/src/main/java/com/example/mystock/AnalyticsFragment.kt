package com.example.mystock

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.utils.ColorTemplate
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AnalyticsFragment : Fragment() {

    private lateinit var db: AppDatabase
    private lateinit var adapter: CategorySummaryAdapter
    private lateinit var sessionManager: SessionManager
    private lateinit var pieChart: PieChart

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_analytics, container, false)
        db = AppDatabase.getDatabase(requireContext())
        sessionManager = SessionManager(requireContext())

        pieChart = view.findViewById(R.id.pieChart)
        setupPieChart()

        val recyclerView = view.findViewById<RecyclerView>(R.id.rvCategorySummary)
        
        adapter = CategorySummaryAdapter { categoryName ->
            val filteredInventory = InventoryFragment.newInstance(
                title = "Update Inventory",
                category = categoryName
            )
            
            parentFragmentManager.beginTransaction()
                .replace(R.id.homeContent, filteredInventory)
                .addToBackStack(null)
                .commit()
        }
        
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = adapter

        val userId = sessionManager.getUserId()

        lifecycleScope.launch {
            db.productDao().getCategorySummaries(userId).collectLatest { summaries ->
                adapter.submitList(summaries)
                updateChartData(summaries)
            }
        }

        return view
    }

    private fun setupPieChart() {
        pieChart.apply {
            description.isEnabled = false
            isDrawHoleEnabled = true
            setHoleColor(Color.TRANSPARENT)
            setTransparentCircleColor(Color.WHITE)
            setTransparentCircleAlpha(110)
            holeRadius = 58f
            transparentCircleRadius = 61f
            setDrawCenterText(true)
            centerText = "Stock Split"
            setCenterTextColor(Color.WHITE)
            setCenterTextSize(18f)
            legend.isEnabled = false 
        }
    }

    private fun updateChartData(summaries: List<CategorySummary>) {
        if (summaries.isEmpty()) return

        val entries = summaries.map { 
            PieEntry(it.totalQuantity.toFloat(), it.category) 
        }

        val dataSet = PieDataSet(entries, "Inventory Categories").apply {
            val colorsList = mutableListOf<Int>()
            for (c in ColorTemplate.COLORFUL_COLORS) colorsList.add(c)
            for (c in ColorTemplate.JOYFUL_COLORS) colorsList.add(c)
            for (c in ColorTemplate.LIBERTY_COLORS) colorsList.add(c)
            
            colors = colorsList
            valueTextColor = Color.WHITE
            valueTextSize = 14f
            sliceSpace = 3f
        }

        val data = PieData(dataSet)
        pieChart.data = data
        pieChart.invalidate() 
        pieChart.animateY(1400)
    }
}