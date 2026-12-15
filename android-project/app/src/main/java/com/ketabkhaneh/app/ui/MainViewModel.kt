package com.ketabkhaneh.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ketabkhaneh.app.audio.AmbientAudioManager
import com.ketabkhaneh.app.aurelius.AureliusOfflineEngine
import com.ketabkhaneh.app.backup.*
import com.ketabkhaneh.app.core.*
import com.ketabkhaneh.app.database.*
import com.ketabkhaneh.app.library.CoverImageStorage
import com.ketabkhaneh.app.library.PdfFileStorage
import com.ketabkhaneh.app.library.PdfMetadataInspection
import com.ketabkhaneh.app.search.OfflineSearchEngine
import com.ketabkhaneh.app.search.SearchResultsBundle
import com.ketabkhaneh.app.settings.AppPreferences
import com.ketabkhaneh.app.settings.AppPreferencesDataStore
import com.ketabkhaneh.app.worker.ReadingReminderWorker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class TimerUiState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val isPomodoro: Boolean = false,
    val pomodoroTargetSeconds: Long = 25 * 60L,
    val selectedBookId: Long? = null,
    val pendingSessionConfirmation: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = KetabkhanehDatabase.getInstance(application)
    private val repository = KetabkhanehRepository(db)
    val prefsStore = AppPreferencesDataStore(application)
    val coverStorage = CoverImageStorage(application)
    val pdfStorage = PdfFileStorage(application)
    val backupManager = BackupManager(application)
    private val _ambientAudioPlaying = MutableStateFlow(false)
    private val _isForeground = MutableStateFlow(true)
    private val _systemReducedOrBatterySave = MutableStateFlow(false)
    private val _environmentTimePhase = MutableStateFlow(EnvironmentTimeResolver.currentPhase())
    private val _preferencesLoaded = MutableStateFlow(false)
    private val _pageTurnTrigger = MutableStateFlow(0)
    private val _sleepTimerMinutes = MutableStateFlow(0)
    private val _sleepTimerRemainingSeconds = MutableStateFlow(0L)
    private val _liveMasterVolume = MutableStateFlow<Float?>(null)
    private val _liveRainIntensity = MutableStateFlow<Float?>(null)
    private val _liveChannelVolumes = MutableStateFlow<Map<AmbientSoundId, Float>>(emptyMap())
    private val _liveChannelEnabled = MutableStateFlow<Map<AmbientSoundId, Boolean>>(emptyMap())

    val sleepTimerMinutes: StateFlow<Int> = _sleepTimerMinutes.asStateFlow()
    val sleepTimerRemainingSeconds: StateFlow<Long> = _sleepTimerRemainingSeconds.asStateFlow()
    val pageTurnTrigger: StateFlow<Int> = _pageTurnTrigger.asStateFlow()
    val systemReducedOrBatterySave: StateFlow<Boolean> = _systemReducedOrBatterySave.asStateFlow()
    val environmentTimePhase: StateFlow<EnvironmentTimePhase> = _environmentTimePhase.asStateFlow()
    val preferencesLoaded: StateFlow<Boolean> = _preferencesLoaded.asStateFlow()

    private var sleepTimerJob: Job? = null
    private var masterVolPersistJob: Job? = null
    private var rainIntensityPersistJob: Job? = null
    private val channelVolPersistJobs = mutableMapOf<AmbientSoundId, Job>()

    private val audioManager = AmbientAudioManager(
        context = application,
        onExternalPauseRequested = { setAmbientAudioPlaying(false) }
    )

    val preferences: StateFlow<AppPreferences> = combine(
        prefsStore.preferencesFlow
            .catch {
                _preferencesLoaded.value = true
                emit(AppPreferences())
            }
            .onEach { _preferencesLoaded.value = true },
        _ambientAudioPlaying,
        combine(_liveMasterVolume, _liveRainIntensity) { master, rain -> master to rain },
        _liveChannelVolumes,
        _liveChannelEnabled
    ) { stored, playing, (masterOverride, rainOverride), volOverrides, enabledOverrides ->
        stored.copy(
            ambientAudioPlaying = playing,
            ambientMasterVolume = masterOverride ?: stored.ambientMasterVolume,
            rainIntensity = rainOverride ?: stored.rainIntensity,
            soundChannelVolume = if (volOverrides.isEmpty()) stored.soundChannelVolume else stored.soundChannelVolume + volOverrides,
            soundChannelEnabled = if (enabledOverrides.isEmpty()) stored.soundChannelEnabled else stored.soundChannelEnabled + enabledOverrides
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    init {
        viewModelScope.launch {
            prefsStore.setEnvironmentTimePhase(_environmentTimePhase.value)
        }
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                refreshEnvironmentTime()
            }
        }
        viewModelScope.launch {
            combine(preferences, _isForeground) { prefs, fg -> prefs to fg }
                .collect { (prefs, fg) ->
                    audioManager.syncState(
                        isPlaying = prefs.ambientAudioPlaying,
                        isMuted = prefs.ambientAudioMuted,
                        isForeground = fg,
                        masterVolume = prefs.ambientMasterVolume,
                        enabledMap = prefs.soundChannelEnabled,
                        volumeMap = prefs.soundChannelVolume
                    )
                }
        }
    }

    val profiles: StateFlow<List<UserProfileEntity>> = repository.observeProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProfile: StateFlow<UserProfileEntity?> = combine(profiles, preferences) { list, prefs ->
        list.firstOrNull { it.id == prefs.activeProfileId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val activeProfileId: Flow<Long?> = activeProfile.map { it?.id }.distinctUntilChanged()

    val libraries: StateFlow<List<LibraryEntity>> = activeProfileId.flatMapLatest { pid ->
        if (pid == null) flowOf(emptyList()) else repository.observeLibraries(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val books: StateFlow<List<BookEntity>> = activeProfileId.flatMapLatest { pid ->
        if (pid == null) flowOf(emptyList()) else repository.observeBooks(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pdfStorageBytes: StateFlow<Long> = activeProfileId.flatMapLatest { pid ->
        if (pid == null) flowOf(0L) else repository.observePdfStorageBytes(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val sessions: StateFlow<List<ReadingSessionEntity>> = activeProfileId.flatMapLatest { pid ->
        if (pid == null) flowOf(emptyList()) else repository.observeSessions(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = activeProfileId.flatMapLatest { pid ->
        if (pid == null) flowOf(emptyList()) else repository.observeNotes(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedNotes: StateFlow<List<NoteEntity>> = activeProfileId.flatMapLatest { pid ->
        if (pid == null) flowOf(emptyList()) else repository.observeTrashedNotes(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<GoalEntity>> = activeProfileId.flatMapLatest { pid ->
        if (pid == null) flowOf(emptyList()) else repository.observeGoals(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val challenges: StateFlow<List<ChallengeEntity>> = activeProfileId.flatMapLatest { pid ->
        if (pid == null) flowOf(emptyList()) else repository.observeChallenges(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val achievements: StateFlow<List<AchievementUnlockEntity>> = activeProfileId.flatMapLatest { pid ->
        if (pid == null) flowOf(emptyList()) else repository.observeAchievements(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val diaryEntries: StateFlow<List<ReadingDiaryEntity>> = activeProfileId.flatMapLatest { pid ->
        if (pid == null) flowOf(emptyList()) else repository.observeDiary(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aureliusMemories: StateFlow<List<AureliusMemoryEntity>> = activeProfileId.flatMapLatest { pid ->
        if (pid == null) flowOf(emptyList()) else repository.observeAureliusMemories(pid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats: StateFlow<ReadingStatsSummary> = combine(books, sessions) { b, s ->
        StatisticsCalculator.compute(b, s)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReadingStatsSummary())

    private val _timerState = MutableStateFlow(TimerUiState())
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()
    private var timerJob: Job? = null

    fun toggleTheme() {
        if (preferences.value.isImmersiveWorldActive) return
        viewModelScope.launch {
            val next = if (preferences.value.themeMode == AppThemeMode.DARK) AppThemeMode.LIGHT else AppThemeMode.DARK
            prefsStore.setThemeMode(next)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        if (preferences.value.isImmersiveWorldActive) return
        viewModelScope.launch {
            prefsStore.setThemeMode(mode)
        }
    }

    fun setPersianDigits(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setPersianDigits(enabled) }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { prefsStore.setFontScale(scale) }
    }

    fun setDailyReminder(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setDailyReminder(enabled)
            ReadingReminderWorker.scheduleDaily(getApplication(), enabled)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch { prefsStore.setOnboardingCompleted(true) }
    }

    fun selectReadingWorld(world: ReadingWorld?) {
        channelVolPersistJobs.values.forEach { it.cancel() }
        channelVolPersistJobs.clear()
        _liveChannelVolumes.value = emptyMap()
        _liveChannelEnabled.value = emptyMap()
        viewModelScope.launch { prefsStore.setReadingWorldWithPreset(world) }
    }

    fun leaveReadingWorld() {
        selectReadingWorld(null)
    }

    fun setAnimationIntensity(intensity: AnimationIntensity) {
        viewModelScope.launch { prefsStore.setAnimationIntensity(intensity) }
    }

    fun setWorldAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setWorldAnimationsEnabled(enabled) }
    }

    fun setParticlesEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setParticlesEnabled(enabled) }
    }

    fun setLightingEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setLightingEffectsEnabled(enabled) }
    }

    fun setRainIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0.25f, 1.0f)
        _liveRainIntensity.value = clamped
        rainIntensityPersistJob?.cancel()
        rainIntensityPersistJob = viewModelScope.launch {
            delay(250L)
            prefsStore.setRainIntensity(clamped)
            _liveRainIntensity.value = null
        }
    }

    fun setRainLightningEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setRainLightningEnabled(enabled) }
    }

    fun triggerPageTurnEffect() {
        _pageTurnTrigger.update { it + 1 }
    }

    fun setSystemReducedOrBatterySave(constrained: Boolean) {
        _systemReducedOrBatterySave.value = constrained
    }

    fun refreshEnvironmentTime() {
        val next = EnvironmentTimeResolver.currentPhase()
        if (_environmentTimePhase.value != next) {
            _environmentTimePhase.value = next
            viewModelScope.launch { prefsStore.setEnvironmentTimePhase(next) }
        }
    }

    fun setAmbientAudioPlaying(playing: Boolean) {
        _ambientAudioPlaying.value = playing
        if (!playing && _sleepTimerRemainingSeconds.value > 0L) {
            sleepTimerJob?.cancel()
            _sleepTimerMinutes.value = 0
            _sleepTimerRemainingSeconds.value = 0L
        }
    }

    fun toggleAmbientAudioPlaying() {
        setAmbientAudioPlaying(!_ambientAudioPlaying.value)
    }

    fun toggleAmbientAudioMuted() {
        val next = !preferences.value.ambientAudioMuted
        viewModelScope.launch { prefsStore.setAmbientMuted(next) }
    }

    fun setAmbientMasterVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _liveMasterVolume.value = clamped
        masterVolPersistJob?.cancel()
        masterVolPersistJob = viewModelScope.launch {
            delay(250L)
            prefsStore.setAmbientMasterVolume(clamped)
            _liveMasterVolume.value = null
        }
    }

    fun setSoundChannelEnabled(soundId: AmbientSoundId, enabled: Boolean) {
        val world = preferences.value.soundscapeWorld
        _liveChannelEnabled.update { it + (soundId to enabled) }
        viewModelScope.launch {
            prefsStore.setSoundChannelEnabled(world, soundId, enabled)
            _liveChannelEnabled.update { it - soundId }
        }
    }

    fun setSoundChannelVolume(soundId: AmbientSoundId, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        val world = preferences.value.soundscapeWorld
        _liveChannelVolumes.update { it + (soundId to clamped) }
        channelVolPersistJobs[soundId]?.cancel()
        channelVolPersistJobs[soundId] = viewModelScope.launch {
            delay(250L)
            prefsStore.setSoundChannelVolume(world, soundId, clamped)
            _liveChannelVolumes.update { it - soundId }
        }
    }

    fun setAmbientSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _sleepTimerMinutes.value = 0
            _sleepTimerRemainingSeconds.value = 0L
            return
        }
        _sleepTimerMinutes.value = minutes
        _sleepTimerRemainingSeconds.value = minutes * 60L
        if (!_ambientAudioPlaying.value) {
            _ambientAudioPlaying.value = true
        }
        sleepTimerJob = viewModelScope.launch {
            while (_sleepTimerRemainingSeconds.value > 0L) {
                delay(1000L)
                _sleepTimerRemainingSeconds.update { (it - 1L).coerceAtLeast(0L) }
            }
            _ambientAudioPlaying.value = false
            _sleepTimerMinutes.value = 0
        }
    }

    fun setAppForeground(foreground: Boolean) {
        _isForeground.value = foreground
    }

    override fun onCleared() {
        sleepTimerJob?.cancel()
        audioManager.releaseAll()
        super.onCleared()
    }

    suspend fun createProfileValidated(
        name: String,
        nickname: String,
        style: ProfilePresentationStyle,
        avatarUri: Uri?
    ): Result<Long> {
        val savedAvatar = avatarUri?.let { coverStorage.saveProfileAvatar(it) }
        val result = repository.createProfile(
            displayName = name,
            nickname = nickname,
            style = style,
            avatarPath = savedAvatar
        )
        if (result.isSuccess) {
            val id = result.getOrThrow()
            prefsStore.setActiveProfile(id)
        } else {
            coverStorage.deleteAvatar(savedAvatar)
        }
        return result
    }

    suspend fun updateProfileValidated(
        profile: UserProfileEntity,
        newName: String,
        newNickname: String,
        newStyle: ProfilePresentationStyle,
        newAvatarUri: Uri?,
        removeAvatar: Boolean
    ): Result<Unit> {
        var finalAvatarPath = profile.avatarPath
        if (removeAvatar) {
            coverStorage.deleteAvatar(profile.avatarPath)
            finalAvatarPath = null
        } else if (newAvatarUri != null) {
            val saved = coverStorage.saveProfileAvatar(newAvatarUri)
            if (saved != null) {
                coverStorage.deleteAvatar(profile.avatarPath)
                finalAvatarPath = saved
            }
        }
        return repository.updateProfile(
            profile.copy(
                displayName = newName,
                nickname = newNickname,
                presentationStyle = newStyle,
                avatarPath = finalAvatarPath
            )
        )
    }

    fun updateActiveProfilePhoto(uri: Uri?) {
        val profile = activeProfile.value ?: return
        viewModelScope.launch {
            if (uri == null) {
                coverStorage.deleteAvatar(profile.avatarPath)
                repository.updateProfile(profile.copy(avatarPath = null))
            } else {
                val saved = coverStorage.saveProfileAvatar(uri) ?: return@launch
                coverStorage.deleteAvatar(profile.avatarPath)
                repository.updateProfile(profile.copy(avatarPath = saved))
            }
        }
    }

    fun deleteProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            val profileBooks = books.value.filter { it.profileId == profile.id }
            profileBooks.forEach {
                coverStorage.deleteCover(it.coverPath)
                pdfStorage.deleteInternalPdf(it.pdfFilePath)
            }
            coverStorage.deleteAvatar(profile.avatarPath)
            repository.deleteProfile(profile)
            val remaining = profiles.value.filter { it.id != profile.id }
            prefsStore.setActiveProfile(remaining.firstOrNull()?.id)
        }
    }

    fun switchProfile(profileId: Long) {
        viewModelScope.launch { prefsStore.setActiveProfile(profileId) }
    }

    private suspend fun requireOrCreateProfileAndLibrary(): Pair<Long, Long> {
        val profile = activeProfile.value
        val pid = profile?.id ?: repository.ensureDefaultProfileForAction("خواننده").also {
            prefsStore.setActiveProfile(it)
        }
        val libs = libraries.value
        val lid = libs.firstOrNull()?.id ?: repository.createLibrary(
            LibraryEntity(profileId = pid, name = "کتابخانه شخصی")
        )
        return pid to lid
    }

    fun addBook(
        title: String,
        author: String,
        totalPages: Int,
        genre: String,
        isbn: String,
        format: BookFormat,
        coverUri: Uri?
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val (pid, lid) = requireOrCreateProfileAndLibrary()
            val savedCover = coverUri?.let { coverStorage.saveCompressedCover(it) }
            repository.addBook(
                BookEntity(
                    profileId = pid,
                    libraryId = lid,
                    title = title.trim(),
                    author = author.trim(),
                    totalPages = totalPages.coerceAtLeast(0),
                    genre = genre.trim(),
                    isbn = isbn.trim(),
                    format = format,
                    coverPath = savedCover,
                    status = ReadingStatus.CURRENTLY_READING
                )
            )
        }
    }

    suspend fun inspectPdfUri(uri: Uri): Result<PdfMetadataInspection> {
        return pdfStorage.inspectSelectedUri(uri)
    }

    suspend fun importPdfBook(
        pdfUri: Uri,
        originalFileName: String,
        title: String,
        author: String,
        genre: String,
        coverUri: Uri?
    ): Result<Long> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("عنوان کتاب نمی‌تواند خالی باشد."))
        }
        val (pid, lid) = requireOrCreateProfileAndLibrary()
        val importResult = pdfStorage.importPdfToPrivateStorage(pdfUri, originalFileName)
            .getOrElse { return Result.failure(it) }

        val duplicate = repository.findDuplicateByPdfHash(pid, importResult.contentHash)
        if (duplicate != null) {
            pdfStorage.deleteInternalPdf(importResult.internalFilePath)
            return Result.failure(IllegalStateException("این فایل PDF قبلاً با عنوان «${duplicate.title}» به کتابخانه اضافه شده است."))
        }

        val savedCover = coverUri?.let { coverStorage.saveCompressedCover(it) }
        val id = repository.addBook(
            BookEntity(
                profileId = pid,
                libraryId = lid,
                title = cleanTitle,
                author = author.trim(),
                genre = genre.trim(),
                format = BookFormat.PDF,
                totalPages = importResult.totalPages,
                currentPage = 0,
                coverPath = savedCover,
                pdfFilePath = importResult.internalFilePath,
                pdfFileSizeBytes = importResult.sizeBytes,
                pdfOriginalFileName = importResult.originalFileName,
                pdfContentHash = importResult.contentHash,
                status = ReadingStatus.NOT_STARTED
            )
        )
        return Result.success(id)
    }

    fun savePdfProgress(book: BookEntity, pageOneBased: Int, scrollOffset: Float, sessionSeconds: Long) {
        viewModelScope.launch {
            repository.updatePdfProgress(book, pageOneBased, scrollOffset, sessionSeconds)
        }
    }

    fun updateBookStatus(book: BookEntity, status: ReadingStatus) {
        viewModelScope.launch {
            repository.updateBook(
                book.copy(
                    status = status,
                    pausedAt = if (status == ReadingStatus.PAUSED) System.currentTimeMillis() else book.pausedAt,
                    completedAt = if (status == ReadingStatus.COMPLETED) System.currentTimeMillis() else book.completedAt
                )
            )
        }
    }

    fun deleteBook(book: BookEntity) {
        viewModelScope.launch {
            coverStorage.deleteCover(book.coverPath)
            pdfStorage.deleteInternalPdf(book.pdfFilePath)
            repository.deleteBook(book)
        }
    }

    fun saveNote(
        type: NoteType,
        content: String,
        bookTitle: String,
        authorName: String,
        pageNumber: Int?,
        tagsCsv: String
    ) {
        if (content.isBlank()) return
        viewModelScope.launch {
            val (pid, _) = requireOrCreateProfileAndLibrary()
            repository.saveNote(
                NoteEntity(
                    profileId = pid,
                    type = type,
                    content = content.trim(),
                    bookTitle = bookTitle.trim(),
                    authorName = authorName.trim(),
                    pageNumber = pageNumber,
                    tagsCsv = tagsCsv.trim()
                )
            )
        }
    }

    fun trashNote(note: NoteEntity) = viewModelScope.launch { repository.trashNote(note) }
    fun restoreNote(note: NoteEntity) = viewModelScope.launch { repository.restoreNote(note) }
    fun deleteNotePermanently(note: NoteEntity) = viewModelScope.launch { repository.deleteNotePermanently(note) }

    fun createGoal(title: String, type: GoalType, target: Int) {
        if (title.isBlank() || target <= 0) return
        viewModelScope.launch {
            val (pid, _) = requireOrCreateProfileAndLibrary()
            repository.insertGoal(GoalEntity(profileId = pid, title = title.trim(), type = type, targetValue = target))
        }
    }

    fun toggleTimerPlayPause() {
        val current = _timerState.value
        if (current.isRunning && !current.isPaused) {
            timerJob?.cancel()
            _timerState.value = current.copy(isPaused = true)
        } else {
            _timerState.value = current.copy(isRunning = true, isPaused = false)
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (true) {
                    delay(1000L)
                    _timerState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1L) }
                }
            }
        }
    }

    fun togglePomodoroMode(enabled: Boolean) {
        _timerState.update { it.copy(isPomodoro = enabled) }
    }

    fun selectTimerBook(bookId: Long?) {
        _timerState.update { it.copy(selectedBookId = bookId) }
    }

    fun requestStopTimer() {
        timerJob?.cancel()
        if (_timerState.value.elapsedSeconds > 0L) {
            _timerState.update { it.copy(isRunning = false, isPaused = false, pendingSessionConfirmation = true) }
        } else {
            resetTimer()
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        _timerState.update {
            TimerUiState(isPomodoro = it.isPomodoro, selectedBookId = it.selectedBookId)
        }
    }

    fun confirmSaveReadingSession(pagesRead: Int, note: String) {
        val snapshot = _timerState.value
        viewModelScope.launch {
            val (pid, _) = requireOrCreateProfileAndLibrary()
            val book = books.value.firstOrNull { it.id == snapshot.selectedBookId }
            repository.recordReadingSession(
                profileId = pid,
                book = book,
                pagesRead = pagesRead,
                durationSeconds = snapshot.elapsedSeconds,
                wasPomodoro = snapshot.isPomodoro,
                note = note
            )
            resetTimer()
        }
    }

    fun searchAll(query: String): SearchResultsBundle {
        return OfflineSearchEngine.search(
            query = query,
            books = books.value,
            notes = notes.value,
            goals = goals.value,
            challenges = challenges.value
        )
    }

    fun askAurelius(prompt: String): String {
        return AureliusOfflineEngine.respond(
            prompt = prompt,
            personality = preferences.value.aureliusPersonality,
            books = books.value,
            stats = stats.value,
            notes = notes.value,
            usePersianDigits = preferences.value.usePersianDigits
        )
    }

    fun exportProfileBackup(password: String?): String {
        val profile = activeProfile.value
        val bundle = BackupBundle(
            profileName = profile?.displayName ?: "پروفایل اصلی",
            books = books.value.map {
                BackupBookDto(it.title, it.author, it.isbn, it.totalPages, it.currentPage, it.genre, it.status.name, it.personalRating)
            },
            notes = notes.value.map {
                BackupNoteDto(it.type.name, it.content, it.bookTitle, it.authorName, it.pageNumber, it.tagsCsv)
            },
            sessions = sessions.value.map {
                BackupSessionDto(it.bookTitleSnapshot, it.pagesRead, it.durationMinutes, it.startedAt)
            }
        )
        val file = backupManager.exportBackup(bundle, password)
        viewModelScope.launch { prefsStore.setLastBackupAt(System.currentTimeMillis()) }
        return file.name
    }
}
