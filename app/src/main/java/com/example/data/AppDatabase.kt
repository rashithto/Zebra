package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "home_items")
data class HomeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val page: Int,
    val row: Int,
    val col: Int,
    val isDock: Boolean = false,
    val dockSlot: Int = -1,
    val itemType: String, // "APP" | "FOLDER"
    val appKey: String? = null,
    val folderId: Long? = null
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val appKeysCsv: String // comma-separated app keys
)

@Entity(tableName = "widgets")
data class WidgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val page: Int,
    val row: Int,
    val col: Int,
    val colSpan: Int,
    val rowSpan: Int,
    val isBuiltIn: Boolean,
    val builtInType: String? = null,
    val appWidgetId: Int = -1
)

@Entity(tableName = "control_tiles")
data class ControlTileEntity(
    @PrimaryKey val tileType: String,
    val orderIndex: Int,
    val isWide: Boolean,
    val enabled: Boolean = true
)

@Entity(tableName = "todos")
data class TodoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val done: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: Int = 1,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "hidden_apps")
data class HiddenAppEntity(
    @PrimaryKey val appKey: String
)

@Entity(tableName = "icon_overrides")
data class IconOverrideEntity(
    @PrimaryKey val appKey: String,
    val overrideCode: String // "DEFAULT" | "ORIGINAL" | "MONO_LETTER" | "RED_DOT" | "RING" | "GRID"
)

@Dao
interface HomeDao {
    @Query("SELECT * FROM home_items ORDER BY page, row, col")
    fun observeHomeItems(): Flow<List<HomeItemEntity>>

    @Query("SELECT * FROM home_items")
    suspend fun getAllHomeItems(): List<HomeItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeItem(item: HomeItemEntity): Long

    @Query("UPDATE home_items SET page = :page, row = :row, col = :col, isDock = :isDock, dockSlot = :dockSlot WHERE id = :id")
    suspend fun moveHomeItem(id: Long, page: Int, row: Int, col: Int, isDock: Boolean, dockSlot: Int)

    @Query("DELETE FROM home_items WHERE id = :id")
    suspend fun deleteHomeItem(id: Long)

    @Query("DELETE FROM home_items WHERE page >= :maxPage")
    suspend fun deleteItemsFromPage(maxPage: Int)

    @Query("DELETE FROM home_items")
    suspend fun clearHomeItems()
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders")
    suspend fun getAllFolders(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Query("UPDATE folders SET name = :name WHERE id = :id")
    suspend fun renameFolder(id: Long, name: String)

    @Query("UPDATE folders SET appKeysCsv = :csv WHERE id = :id")
    suspend fun updateFolderApps(id: Long, csv: String)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteFolder(id: Long)

    @Query("DELETE FROM folders")
    suspend fun clearFolders()
}

@Dao
interface WidgetDao {
    @Query("SELECT * FROM widgets ORDER BY page, row, col")
    fun observeWidgets(): Flow<List<WidgetEntity>>

    @Query("SELECT * FROM widgets")
    suspend fun getAllWidgets(): List<WidgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWidget(widget: WidgetEntity): Long

    @Query("UPDATE widgets SET colSpan = :colSpan, rowSpan = :rowSpan, page = :page, row = :row, col = :col WHERE id = :id")
    suspend fun updateWidgetBounds(id: Long, page: Int, row: Int, col: Int, colSpan: Int, rowSpan: Int)

    @Query("DELETE FROM widgets WHERE id = :id")
    suspend fun deleteWidget(id: Long)

    @Query("DELETE FROM widgets")
    suspend fun clearWidgets()
}

@Dao
interface ControlTileDao {
    @Query("SELECT * FROM control_tiles ORDER BY orderIndex")
    fun observeTiles(): Flow<List<ControlTileEntity>>

    @Query("SELECT * FROM control_tiles ORDER BY orderIndex")
    suspend fun getAllTiles(): List<ControlTileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTiles(tiles: List<ControlTileEntity>)

    @Query("DELETE FROM control_tiles")
    suspend fun clearTiles()
}

@Dao
interface ExtrasDao {
    @Query("SELECT * FROM todos ORDER BY done ASC, createdAt DESC")
    fun observeTodos(): Flow<List<TodoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTodo(todo: TodoEntity): Long

    @Query("UPDATE todos SET done = :done WHERE id = :id")
    suspend fun setTodoDone(id: Long, done: Boolean)

    @Query("DELETE FROM todos WHERE id = :id")
    suspend fun deleteTodo(id: Long)

    @Query("SELECT * FROM notes WHERE id = 1")
    fun observeNote(): Flow<NoteEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveNote(note: NoteEntity)

    @Query("SELECT * FROM hidden_apps")
    fun observeHiddenApps(): Flow<List<HiddenAppEntity>>

    @Query("SELECT * FROM hidden_apps")
    suspend fun getHiddenApps(): List<HiddenAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun hideApp(entity: HiddenAppEntity)

    @Query("DELETE FROM hidden_apps WHERE appKey = :appKey")
    suspend fun unhideApp(appKey: String)

    @Query("DELETE FROM hidden_apps")
    suspend fun clearHiddenApps()

    @Query("SELECT * FROM icon_overrides")
    fun observeIconOverrides(): Flow<List<IconOverrideEntity>>

    @Query("SELECT * FROM icon_overrides")
    suspend fun getIconOverrides(): List<IconOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setIconOverride(entity: IconOverrideEntity)

    @Query("DELETE FROM icon_overrides WHERE appKey = :appKey")
    suspend fun removeIconOverride(appKey: String)

    @Query("DELETE FROM icon_overrides")
    suspend fun clearIconOverrides()
}

@Database(
    entities = [
        HomeItemEntity::class,
        FolderEntity::class,
        WidgetEntity::class,
        ControlTileEntity::class,
        TodoEntity::class,
        NoteEntity::class,
        HiddenAppEntity::class,
        IconOverrideEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LaunchDatabase : RoomDatabase() {
    abstract fun homeDao(): HomeDao
    abstract fun folderDao(): FolderDao
    abstract fun widgetDao(): WidgetDao
    abstract fun controlTileDao(): ControlTileDao
    abstract fun extrasDao(): ExtrasDao

    companion object {
        @Volatile
        private var INSTANCE: LaunchDatabase? = null

        fun getInstance(context: Context): LaunchDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LaunchDatabase::class.java,
                    "launch_database.db"
                ).fallbackToDestructiveMigration(true)
                    .fallbackToDestructiveMigrationOnDowngrade(true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

class LaunchRepository(private val db: LaunchDatabase) {
    val homeItems: Flow<List<HomeItemEntity>> = db.homeDao().observeHomeItems()
    val folders: Flow<List<FolderEntity>> = db.folderDao().observeFolders()
    val widgets: Flow<List<WidgetEntity>> = db.widgetDao().observeWidgets()
    val controlTiles: Flow<List<ControlTileEntity>> = db.controlTileDao().observeTiles()
    val todos: Flow<List<TodoEntity>> = db.extrasDao().observeTodos()
    val note: Flow<NoteEntity?> = db.extrasDao().observeNote()
    val hiddenApps: Flow<List<HiddenAppEntity>> = db.extrasDao().observeHiddenApps()
    val iconOverrides: Flow<List<IconOverrideEntity>> = db.extrasDao().observeIconOverrides()

    suspend fun ensureDefaultsSeeded() {
        if (db.controlTileDao().getAllTiles().isEmpty()) {
            val defaults = listOf(
                ControlTileEntity(ControlTileType.WIFI.name, 0, isWide = true, enabled = true),
                ControlTileEntity(ControlTileType.BLUETOOTH.name, 1, isWide = true, enabled = true),
                ControlTileEntity(ControlTileType.TORCH.name, 2, isWide = false, enabled = true),
                ControlTileEntity(ControlTileType.DND.name, 3, isWide = false, enabled = true),
                ControlTileEntity(ControlTileType.ROTATION.name, 4, isWide = false, enabled = true),
                ControlTileEntity(ControlTileType.BATTERY_SAVER.name, 5, isWide = false, enabled = true),
                ControlTileEntity(ControlTileType.AIRPLANE.name, 6, isWide = false, enabled = true),
                ControlTileEntity(ControlTileType.MOBILE_DATA.name, 7, isWide = false, enabled = true),
                ControlTileEntity(ControlTileType.AOD.name, 8, isWide = false, enabled = true),
                ControlTileEntity(ControlTileType.WALLPAPER.name, 9, isWide = false, enabled = true)
            )
            db.controlTileDao().insertTiles(defaults)
        }
        if (db.widgetDao().getAllWidgets().isEmpty()) {
            db.widgetDao().insertWidget(
                WidgetEntity(
                    page = 0,
                    row = 0,
                    col = 0,
                    colSpan = 4,
                    rowSpan = 2,
                    isBuiltIn = true,
                    builtInType = BuiltInWidgetType.CLOCK.name
                )
            )
            db.widgetDao().insertWidget(
                WidgetEntity(
                    page = 0,
                    row = 2,
                    col = 0,
                    colSpan = 2,
                    rowSpan = 1,
                    isBuiltIn = true,
                    builtInType = BuiltInWidgetType.WEATHER.name
                )
            )
            db.widgetDao().insertWidget(
                WidgetEntity(
                    page = 0,
                    row = 2,
                    col = 2,
                    colSpan = 2,
                    rowSpan = 1,
                    isBuiltIn = true,
                    builtInType = BuiltInWidgetType.BATTERY.name
                )
            )
        }
    }

    suspend fun seedInitialAppsIfEmpty(apps: List<AppInfo>) {
        if (db.homeDao().getAllHomeItems().isNotEmpty() || apps.isEmpty()) return
        val dockApps = apps.take(4)
        dockApps.forEachIndexed { idx, app ->
            db.homeDao().insertHomeItem(
                HomeItemEntity(
                    page = 0,
                    row = 0,
                    col = idx,
                    isDock = true,
                    dockSlot = idx,
                    itemType = "APP",
                    appKey = app.key
                )
            )
        }
        val homeApps = apps.drop(4).take(4)
        homeApps.forEachIndexed { idx, app ->
            db.homeDao().insertHomeItem(
                HomeItemEntity(
                    page = 0,
                    row = 4,
                    col = idx,
                    isDock = false,
                    itemType = "APP",
                    appKey = app.key
                )
            )
        }
        val folderApps = apps.drop(8).take(4)
        if (folderApps.size >= 2) {
            val folderId = db.folderDao().insertFolder(
                FolderEntity(
                    name = "Essential",
                    appKeysCsv = folderApps.joinToString(",") { it.key }
                )
            )
            db.homeDao().insertHomeItem(
                HomeItemEntity(
                    page = 0,
                    row = 5,
                    col = 0,
                    isDock = false,
                    itemType = "FOLDER",
                    folderId = folderId
                )
            )
        }
    }

    suspend fun addAppToHome(appKey: String, page: Int, row: Int, col: Int, isDock: Boolean = false, dockSlot: Int = -1) {
        db.homeDao().insertHomeItem(
            HomeItemEntity(
                page = page,
                row = row,
                col = col,
                isDock = isDock,
                dockSlot = dockSlot,
                itemType = "APP",
                appKey = appKey
            )
        )
    }

    suspend fun moveHomeItem(id: Long, page: Int, row: Int, col: Int, isDock: Boolean, dockSlot: Int) {
        db.homeDao().moveHomeItem(id, page, row, col, isDock, dockSlot)
    }

    suspend fun removeHomeItem(id: Long) {
        db.homeDao().deleteHomeItem(id)
    }

    suspend fun trimItemsPastPage(pageCount: Int) {
        db.homeDao().deleteItemsFromPage(pageCount)
    }

    suspend fun createFolder(name: String, appKeys: List<String>, page: Int, row: Int, col: Int): Long {
        val folderId = db.folderDao().insertFolder(
            FolderEntity(name = name, appKeysCsv = appKeys.distinct().joinToString(","))
        )
        db.homeDao().insertHomeItem(
            HomeItemEntity(
                page = page,
                row = row,
                col = col,
                itemType = "FOLDER",
                folderId = folderId
            )
        )
        return folderId
    }

    suspend fun renameFolder(id: Long, name: String) = db.folderDao().renameFolder(id, name)

    suspend fun updateFolderApps(id: Long, appKeys: List<String>) {
        val clean = appKeys.distinct().filter { it.isNotBlank() }
        db.folderDao().updateFolderApps(id, clean.joinToString(","))
    }

    suspend fun deleteFolderAndItem(homeItemId: Long, folderId: Long) {
        db.homeDao().deleteHomeItem(homeItemId)
        db.folderDao().deleteFolder(folderId)
    }

    suspend fun addWidget(widget: WidgetEntity): Long = db.widgetDao().insertWidget(widget)

    suspend fun updateWidgetBounds(id: Long, page: Int, row: Int, col: Int, colSpan: Int, rowSpan: Int) {
        db.widgetDao().updateWidgetBounds(id, page, row, col, colSpan, rowSpan)
    }

    suspend fun deleteWidget(id: Long) = db.widgetDao().deleteWidget(id)

    suspend fun saveControlTiles(tiles: List<ControlTileEntity>) {
        db.controlTileDao().clearTiles()
        db.controlTileDao().insertTiles(tiles.mapIndexed { i, t -> t.copy(orderIndex = i) })
    }

    suspend fun addTodo(text: String) {
        if (text.isNotBlank()) db.extrasDao().insertTodo(TodoEntity(text = text.trim()))
    }

    suspend fun setTodoDone(id: Long, done: Boolean) = db.extrasDao().setTodoDone(id, done)

    suspend fun deleteTodo(id: Long) = db.extrasDao().deleteTodo(id)

    suspend fun saveNote(content: String) = db.extrasDao().saveNote(NoteEntity(id = 1, content = content))

    suspend fun setHidden(appKey: String, hidden: Boolean) {
        if (hidden) db.extrasDao().hideApp(HiddenAppEntity(appKey))
        else db.extrasDao().unhideApp(appKey)
    }

    suspend fun setIconOverride(appKey: String, code: String) {
        if (code == "DEFAULT") db.extrasDao().removeIconOverride(appKey)
        else db.extrasDao().setIconOverride(IconOverrideEntity(appKey, code))
    }

    suspend fun snapshotAll() = DatabaseSnapshot(
        homeItems = db.homeDao().getAllHomeItems(),
        folders = db.folderDao().getAllFolders(),
        widgets = db.widgetDao().getAllWidgets(),
        controlTiles = db.controlTileDao().getAllTiles(),
        hiddenApps = db.extrasDao().getHiddenApps().map { it.appKey },
        iconOverrides = db.extrasDao().getIconOverrides()
    )

    suspend fun restoreAll(snapshot: DatabaseSnapshot) {
        db.homeDao().clearHomeItems()
        db.folderDao().clearFolders()
        db.widgetDao().clearWidgets()
        db.controlTileDao().clearTiles()
        db.extrasDao().clearHiddenApps()
        db.extrasDao().clearIconOverrides()

        snapshot.folders.forEach { db.folderDao().insertFolder(it) }
        snapshot.homeItems.forEach { db.homeDao().insertHomeItem(it) }
        snapshot.widgets.forEach { db.widgetDao().insertWidget(it) }
        if (snapshot.controlTiles.isNotEmpty()) db.controlTileDao().insertTiles(snapshot.controlTiles)
        snapshot.hiddenApps.forEach { db.extrasDao().hideApp(HiddenAppEntity(it)) }
        snapshot.iconOverrides.forEach { db.extrasDao().setIconOverride(it) }
    }
}

data class DatabaseSnapshot(
    val homeItems: List<HomeItemEntity>,
    val folders: List<FolderEntity>,
    val widgets: List<WidgetEntity>,
    val controlTiles: List<ControlTileEntity>,
    val hiddenApps: List<String>,
    val iconOverrides: List<IconOverrideEntity>
)
