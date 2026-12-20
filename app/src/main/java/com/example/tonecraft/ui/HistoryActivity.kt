package com.example.tonecraft.ui

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tonecraft.R
import com.example.tonecraft.data.RewriteResult
import com.example.tonecraft.databinding.ActivityHistoryBinding
import com.example.tonecraft.util.AppContainer
import com.google.android.material.snackbar.Snackbar

class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private lateinit var adapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        adapter = HistoryAdapter(
            onClick = { item ->
                startActivity(
                    CompareActivity.createIntent(
                        this,
                        item,
                        readOnly = true
                    )
                )
            },
            onDelete = { item, position -> deleteWithUndo(item, position) }
        )

        binding.rvHistory.layoutManager = LinearLayoutManager(this)
        binding.rvHistory.adapter = adapter

        ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                val item = adapter.itemAt(position) ?: return
                deleteWithUndo(item, position)
            }
        }).attachToRecyclerView(binding.rvHistory)

        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        val items = AppContainer.historyStore.getAll()
        adapter.submit(items)
        binding.tvEmptyHistory.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        binding.rvHistory.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun deleteWithUndo(item: RewriteResult, position: Int) {
        val removed = AppContainer.historyStore.delete(item.id) ?: return
        adapter.removeAt(position)
        refreshEmptyState()
        Snackbar.make(binding.historyRoot, R.string.history_deleted, Snackbar.LENGTH_LONG)
            .setAction(R.string.undo) {
                AppContainer.historyStore.restore(removed, position)
                refresh()
            }
            .show()
    }

    private fun refreshEmptyState() {
        val empty = adapter.itemCount == 0
        binding.tvEmptyHistory.visibility = if (empty) View.VISIBLE else View.GONE
        binding.rvHistory.visibility = if (empty) View.GONE else View.VISIBLE
    }
}
