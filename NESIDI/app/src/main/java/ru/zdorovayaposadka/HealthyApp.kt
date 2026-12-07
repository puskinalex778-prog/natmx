package ru.zdorovayaposadka

import android.app.Application
import ru.zdorovayaposadka.data.HealthyDatabase
import ru.zdorovayaposadka.data.HealthyRepository

class HealthyApp : Application() {
    val repository by lazy { HealthyRepository(this, HealthyDatabase.get(this).dao()) }
}
