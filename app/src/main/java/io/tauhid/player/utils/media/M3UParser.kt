package io.tauhid.player.utils.media

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Data class representing a parsed M3U playlist entry
 */
data class M3UPlaylistItem(
  val url: String,
  val title: String? = null,
  val duration: Int = -1, // Duration in seconds, -1 if unknown
  val tvgLogo: String? = null, // Logo URL if present in EXTINF
  val groupTitle: String? = null, // Group title for categorization
)

/**
 * Result of M3U playlist parsing
 */
sealed class M3UParseResult {
  data class Success(val playlistName: String, val items: List<M3UPlaylistItem>) : M3UParseResult()
  data class Error(val message: String, val exception: Throwable? = null) : M3UParseResult()
}

/**
 * Parser for M3U and M3U8 playlist files
 * Supports both simple M3U format and extended M3U format with EXTINF tags
 */
object M3UParser {
  private const val TAG = "M3UParser"
  /**
   * Parse an M3U/M3U8 playlist from a local file URI
   */
  suspend fun parseFromUri(context: Context, uri: Uri): M3UParseResult = withContext(Dispatchers.IO) {
    try {
      Log.d(TAG, "Parsing M3U playlist from URI: $uri")
      
      val content = context.contentResolver.openInputStream(uri)?.use { inputStream ->
        BufferedReader(InputStreamReader(inputStream, "UTF-8")).use { reader ->
          reader.readText()
        }
      } ?: return@withContext M3UParseResult.Error("Failed to open file")
      
      // Get filename for playlist name
      val filename = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (nameIndex >= 0 && cursor.moveToFirst()) {
          cursor.getString(nameIndex)
        } else null
      } ?: uri.lastPathSegment ?: "Local M3U Playlist"
      
      parseContent(content, filename)
    } catch (e: Exception) {
      Log.e(TAG, "Error parsing M3U playlist from URI", e)
      M3UParseResult.Error("Failed to parse playlist: ${e.message}", e)
    }
  }
  
  /**
   * Parse M3U/M3U8 content from string
   */
  fun parseContent(content: String, sourceName: String? = null): M3UParseResult {
    try {
      val lines = content.lines().map { it.trim() }.filter { it.isNotEmpty() }
      
      if (lines.isEmpty()) {
        return M3UParseResult.Error("Playlist is empty")
      }
      
      // Check if it's an extended M3U format
      lines.firstOrNull()?.startsWith("#EXTM3U") == true
      
      val items = mutableListOf<M3UPlaylistItem>()
      var currentTitle: String? = null
      var currentDuration: Int = -1
      var currentTvgLogo: String? = null
      var currentGroupTitle: String? = null
      
      for (line in lines) {
        when {
          line.startsWith("#EXTM3U") -> {
            // Playlist header, skip
            continue
          }
          
          line.startsWith("#EXTINF:") -> {
            // Extended info line: #EXTINF:duration,title
            val info = line.substring(8) // Remove "#EXTINF:"
            val parts = info.split(",", limit = 2)
            
            // Parse duration
            currentDuration = parts.firstOrNull()?.trim()?.split(" ")?.firstOrNull()?.toIntOrNull() ?: -1
            
            // Parse title (second part after comma)
            currentTitle = if (parts.size > 1) parts[1].trim() else null
            
            // Parse additional attributes from the duration part (tvg-logo, group-title, etc.)
            if (parts.isNotEmpty()) {
              val attributesPart = parts[0]
              currentTvgLogo = extractAttribute(attributesPart, "tvg-logo")
              currentGroupTitle = extractAttribute(attributesPart, "group-title")
            }
          }
          
          line.startsWith("#EXT-X-") -> {
            // HLS-specific tags, skip for now
            continue
          }
          
          line.startsWith("#") -> {
            // Other comment lines, skip
            continue
          }
          
          else -> {
            val mediaUrl = line
            
            // Generate a title if none was provided
            val title = currentTitle ?: extractTitleFromPath(mediaUrl)
            
            items.add(
              M3UPlaylistItem(
                url = mediaUrl,
                title = title,
                duration = currentDuration,
                tvgLogo = currentTvgLogo,
                groupTitle = currentGroupTitle
              )
            )
            
            // Reset current info for next entry
            currentTitle = null
            currentDuration = -1
            currentTvgLogo = null
            currentGroupTitle = null
          }
        }
      }
      
      if (items.isEmpty()) {
        return M3UParseResult.Error("No valid media URLs found in playlist")
      }
      
      val playlistName = sourceName
        ?.substringBeforeLast('.', sourceName)
        ?.replace('_', ' ')
        ?.replace('-', ' ')
        ?.trim()
        ?.ifEmpty { "M3U Playlist" }
        ?: "M3U Playlist"
      
      Log.d(TAG, "Successfully parsed M3U playlist with ${items.size} items")
      return M3UParseResult.Success(playlistName, items)
      
    } catch (e: Exception) {
      Log.e(TAG, "Error parsing M3U content", e)
      return M3UParseResult.Error("Failed to parse playlist content: ${e.message}", e)
    }
  }
  
  /**
   * Extract attribute value from EXTINF line
   * Example: tvg-logo="http://example.com/logo.png"
   */
  private fun extractAttribute(line: String, attributeName: String): String? {
    val pattern = """$attributeName="([^"]+)"""".toRegex()
    return pattern.find(line)?.groupValues?.getOrNull(1)
  }
  
  /**
   * Extract a readable title from a local path.
   */
  private fun extractTitleFromPath(path: String): String {
    val filename = path.substringAfterLast('/')
    return Uri.decode(filename.substringBeforeLast('.'))
      .replace('_', ' ')
      .replace('-', ' ')
      .take(50)
      .ifBlank { "M3U Playlist" }
  }

}
