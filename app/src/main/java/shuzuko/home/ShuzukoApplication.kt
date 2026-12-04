package shuzuko.home

import android.app.Application
import shuzuko.home.data.local.PreferencesManager
import shuzuko.home.data.remote.UserCloudStore
import shuzuko.home.data.repository.AuthRepositoryImpl
import shuzuko.home.data.repository.HomeAssistantRepositoryImpl
import shuzuko.home.domain.repository.AuthRepository
import shuzuko.home.domain.repository.HomeAssistantRepository

class ShuzukoApplication : Application() {

    lateinit var preferencesManager: PreferencesManager
        private set

    lateinit var authRepository: AuthRepository
        private set

    lateinit var homeAssistantRepository: HomeAssistantRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        preferencesManager = PreferencesManager(this)
        val cloudStore = UserCloudStore()
        authRepository = AuthRepositoryImpl(preferencesManager, cloudStore)
        homeAssistantRepository = HomeAssistantRepositoryImpl(preferencesManager, cloudStore)
    }

    companion object {
        lateinit var instance: ShuzukoApplication
            private set
    }
}
