package com.personallife.app.core.ui

import androidx.annotation.DrawableRes
import com.personallife.app.R

enum class Tab(val label: String, @get:DrawableRes val icon: Int, @get:DrawableRes val activeIcon: Int) {
    HOME("Home", R.drawable.tab_home, R.drawable.tab_home_on),
    JOURNAL("Jurnal", R.drawable.tab_jurnal, R.drawable.tab_jurnal_on),
    TASK("Task", R.drawable.tab_task, R.drawable.tab_task_on),
    FITNESS("Fitness", R.drawable.tab_fitness, R.drawable.tab_fitness_on),
    YOU("You", R.drawable.tab_you, R.drawable.tab_you_on);

    val route get() = name.lowercase()
}
