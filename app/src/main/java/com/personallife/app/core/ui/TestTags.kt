package com.personallife.app.core.ui

/** Stable Compose IDs for Maestro. Never derive IDs from translated labels or user data. */
object TestTags {
    fun tab(tab: Tab) = "tab_${tab.route}"
    fun screen(tab: Tab) = "${tab.route}_screen"
    const val HOME_TASK_INPUT = "home_task_input"
    const val HOME_TASK_ADD = "home_task_add"
    const val HOME_TASK_SEND = "home_task_send"
    const val HOME_TASK_EMPTY = "home_task_empty"
    fun homeTaskCheck(id: Long) = "home_task_check_$id"
    const val TASK_COMPLETED = "task_completed"
    const val NUTRITION_MORNING_SKIP = "nutrition_morning_skip"
}
