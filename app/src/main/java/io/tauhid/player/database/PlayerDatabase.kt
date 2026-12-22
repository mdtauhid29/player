package io.tauhid.player.database

import androidx.room.Database
import androidx.room.RoomDatabase
import io.tauhid.player.database.dao.PlaybackStateDao
import io.tauhid.player.database.dao.PlaylistDao
import io.tauhid.player.database.dao.RecentlyPlayedDao
import io.tauhid.player.database.dao.VideoMetadataDao
import io.tauhid.player.database.entities.PlaybackStateEntity
import io.tauhid.player.database.entities.PlaylistEntity
import io.tauhid.player.database.entities.PlaylistItemEntity
import io.tauhid.player.database.entities.RecentlyPlayedEntity
import io.tauhid.player.database.entities.VideoMetadataEntity

@Database(
  entities = [
    PlaybackStateEntity::class,
    RecentlyPlayedEntity::class,
    VideoMetadataEntity::class,
    PlaylistEntity::class,
    PlaylistItemEntity::class,
  ],
  version = 10,
  exportSchema = false,
)
abstract class PlayerDatabase : RoomDatabase() {
  abstract fun videoDataDao(): PlaybackStateDao

  abstract fun recentlyPlayedDao(): RecentlyPlayedDao

  abstract fun videoMetadataDao(): VideoMetadataDao

  abstract fun playlistDao(): PlaylistDao
}
