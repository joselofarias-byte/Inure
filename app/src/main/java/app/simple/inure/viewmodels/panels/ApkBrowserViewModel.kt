package app.simple.inure.viewmodels.panels

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import app.simple.inure.constants.SortConstant
import app.simple.inure.extensions.viewmodels.WrappedViewModel
import app.simple.inure.models.ApkFile
import app.simple.inure.preferences.ApkBrowserPreferences
import app.simple.inure.util.ApkFolderScanner
import app.simple.inure.util.DateUtils.toDate
import app.simple.inure.util.FlagUtils
import app.simple.inure.util.SortApks.getSortedList
import app.simple.inure.util.StoragePathUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ApkBrowserViewModel(application: Application) : WrappedViewModel(application) {
    var keywords = ""
    private var files = emptyList<ApkFile>()
    private var scanJob: Job? = null
    private var displayJob: Job? = null
    private var searchJob: Job? = null
    private var scanCompleted = false
    private val pathData = MutableLiveData<ArrayList<ApkFile>>()
    private val searchData = MutableLiveData<ArrayList<ApkFile>>()
    private val info = MutableLiveData<String>()

    fun getApkFiles(): LiveData<ArrayList<ApkFile>> = pathData
    fun getSearchResults(): LiveData<ArrayList<ApkFile>> = searchData
    fun getPathInfo(): LiveData<String> = info
    fun shouldShowLoader(): Boolean = !scanCompleted

    fun refresh() {
        scanJob?.cancel()
        displayJob?.cancel()
        searchJob?.cancel()
        scanCompleted = false
        scanJob = viewModelScope.launch {
            val scanned = withContext(Dispatchers.IO) {
                val scope = this
                val context = applicationContext()
                val roots = ApkBrowserPreferences.getScanFolders()
                    .mapNotNull { StoragePathUtils.scanFolderOrNull(context, File(it)) }
                var lastProgress = -250L
                ApkFolderScanner.scan(roots, object : ApkFolderScanner.Observer {
                    override fun checkCancelled() = scope.ensureActive()
                    override fun onDirectory(directory: File) {
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastProgress >= 250L) {
                            lastProgress = now
                            info.postValue(directory.absolutePath)
                        }
                    }
                }).map(::ApkFile)
            }
            files = scanned
            scanCompleted = true
            filter()
        }
    }

    fun filter() {
        if (!scanCompleted) return
        displayJob?.cancel()
        val snapshot = files
        displayJob = viewModelScope.launch {
            pathData.value = withContext(Dispatchers.IO) { select(snapshot, "") }
        }
        if (keywords.isNotEmpty()) search(keywords)
    }

    fun sort() = filter()

    fun search(keyword: String) {
        keywords = keyword
        searchJob?.cancel()
        val snapshot = files
        searchJob = viewModelScope.launch {
            searchData.value = if (keyword.isEmpty()) arrayListOf() else {
                withContext(Dispatchers.IO) { select(snapshot, keyword) }
            }
        }
    }

    private fun select(snapshot: List<ApkFile>, keyword: String): ArrayList<ApkFile> {
        val filter = ApkBrowserPreferences.getApkFilter()
        val showHidden = FlagUtils.isFlagSet(filter, SortConstant.APKS_HIDDEN)
        val type = keyword.takeIf { it.startsWith('$') }?.drop(1)
        val result = snapshot.filterTo(ArrayList()) {
            val file = it.file
            val extension = ApkFolderScanner.extension(file)
            val flag = when (extension) {
                "apk" -> SortConstant.APKS_APK
                "apks" -> SortConstant.APKS_APKS
                "apkm" -> SortConstant.APKS_APKM
                "xapk" -> SortConstant.APKS_XAPK
                else -> return@filterTo false
            }
            (showHidden || !ApkFolderScanner.isHidden(file)) && when {
                type != null -> extension.equals(type, ignoreCase = true)
                !FlagUtils.isFlagSet(filter, flag) -> false
                keyword.isEmpty() -> true
                else -> file.absolutePath.contains(keyword, true) ||
                        file.lastModified().toDate().contains(keyword, true)
            }
        }
        result.getSortedList(ApkBrowserPreferences.getSortStyle(), ApkBrowserPreferences.isReverseSorting())
        return result
    }

    fun remove(file: ApkFile) {
        displayJob?.cancel()
        searchJob?.cancel()
        files = files.filterNot { it.file == file.file }
    }
}
