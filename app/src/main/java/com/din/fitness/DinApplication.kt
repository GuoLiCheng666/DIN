package com.din.fitness

import android.app.Application
import com.din.fitness.data.local.DinDatabase
import com.din.fitness.data.preferences.AppPreferences
import com.din.fitness.data.repository.CommunityRepository
import com.din.fitness.data.repository.HealthRepository
import com.din.fitness.data.repository.LocalCommunityRepository
import com.din.fitness.data.repository.LocalHealthRepository
import com.din.fitness.data.repository.LocalProfileRepository
import com.din.fitness.data.repository.LocalWorkoutRepository
import com.din.fitness.data.repository.ProfileRepository
import com.din.fitness.data.repository.WorkoutRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: DinDatabase = DinDatabase.getInstance(application)
    val preferences: AppPreferences = AppPreferences(application)

    val healthRepository: HealthRepository = LocalHealthRepository(database.dailyLogDao())
    val workoutRepository: WorkoutRepository = LocalWorkoutRepository(database.workoutRecordDao())
    val communityRepository: CommunityRepository = LocalCommunityRepository(
        communityDao = database.communityDao(),
        userProfileDao = database.userProfileDao()
    )
    val profileRepository: ProfileRepository = LocalProfileRepository(database)
}

class DinApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            DinDatabase.ensureSeeded(container.database)
        }
    }
}
