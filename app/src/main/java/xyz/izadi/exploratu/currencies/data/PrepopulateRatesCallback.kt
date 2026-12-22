package xyz.izadi.exploratu.currencies.data

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Lazy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import xyz.izadi.exploratu.currencies.data.models.OfflineRates
import xyz.izadi.exploratu.di.ApplicationScope
import javax.inject.Inject

class PrepopulateRatesCallback @Inject constructor(
    private val ratesDao: Lazy<RatesDao>,
    @ApplicationScope private val scope: CoroutineScope
) : RoomDatabase.Callback() {

    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)

        scope.launch(Dispatchers.IO) {
            ratesDao.get().insertRates(OfflineRates.defaultRates())
        }
    }
}
