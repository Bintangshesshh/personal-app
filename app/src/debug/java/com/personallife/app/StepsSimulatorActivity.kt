package com.personallife.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.personallife.app.core.data.LifeDatabase
import com.personallife.app.core.data.fitness.StepSimulation
import com.personallife.app.core.data.fitness.StepSimulationScenario
import com.personallife.app.core.data.fitness.StepSource
import com.personallife.app.core.data.fitness.StepsDaily
import com.personallife.app.core.data.fitness.StepsRepository
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Debug-only entry point used by device-free Maestro flows to seed deterministic step caches. */
@AndroidEntryPoint
class StepsSimulatorActivity : ComponentActivity() {
    @Inject lateinit var database: LifeDatabase
    @Inject lateinit var steps: StepsRepository
    @Inject lateinit var simulation: StepSimulation

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scenario = when (intent?.data?.lastPathSegment) {
            "health" -> StepSimulationScenario.HEALTH_CONNECT
            "sensor" -> StepSimulationScenario.PHONE_SENSOR
            "denied" -> StepSimulationScenario.DENIED
            else -> null
        }
        if (scenario == null) {
            finish()
            return
        }
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                database.clearAllTables()
                simulation.set(scenario)
                if (scenario != StepSimulationScenario.DENIED) {
                    val today = LocalDate.now().toEpochDay()
                    val now = System.currentTimeMillis()
                    val healthSteps = listOf(4180L, 6020L, 5310L, 7480L, 6890L, 8050L, 6820L)
                    val healthMeters = listOf(3200.0, 4550.0, 4090.0, 5620.0, 5200.0, 6080.0, 5120.0)
                    val sensorSteps = listOf(3100L, 4420L, 3980L, 5210L, 4890L, 5540L, 5120L)
                    val isHealth = scenario == StepSimulationScenario.HEALTH_CONNECT
                    val values = if (isHealth) healthSteps else sensorSteps
                    values.forEachIndexed { index, value ->
                        steps.save(StepsDaily(
                            day = today - 6 + index,
                            steps = value,
                            distanceMeters = if (isHealth) healthMeters[index] else null,
                            source = if (isHealth) StepSource.HEALTH_CONNECT else StepSource.PHONE_SENSOR,
                            syncedAt = now,
                        ))
                    }
                }
            }
            startActivity(Intent(this@StepsSimulatorActivity, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_STEPS, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            })
            finish()
        }
    }
}
