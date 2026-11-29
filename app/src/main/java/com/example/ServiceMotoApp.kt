package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.CsvCatalogImporter
import com.example.data.repository.ServiceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ServiceMotoApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: AppDatabase
        private set
    lateinit var repository: ServiceRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        val importer = CsvCatalogImporter(this, database)
        repository = ServiceRepository(database, importer)
        appScope.launch {
            repository.initialize()
        }
    }
}
