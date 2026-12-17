package com.personallife.app.core.ui

/** Stable Compose IDs for Maestro. Never derive IDs from translated labels or user data. */
object TestTags {
    const val PROBE = "you_probe"
    const val HEALTH = "probe_health"
    const val COUNTER = "probe_counter"
    const val LOCATION = "probe_location"
    const val GALLERY = "gallery_screen"
    const val THEMES = "gallery_themes"
    const val LIGHT = "gallery_light"
    const val DARK = "gallery_dark"
    const val CALORIES = "gallery_calories"
    const val STEPS = "gallery_steps"
    const val CALORIE_RING = "gallery_calorie_ring"
    const val STEP_RING = "gallery_step_ring"
    const val GROUP = "gallery_group"
    const val TODAY = "gallery_today"
    const val SOON = "gallery_soon"
    const val DONE = "gallery_done"
    const val ROWS = "gallery_rows"
    fun sampleCheck(index: Int) = "gallery_check_$index"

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
