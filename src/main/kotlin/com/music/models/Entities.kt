package com.music.models

import kotlinx.serialization.Serializable
import org.jetbrains.exposed.dao.id.UUIDTable
import org.jetbrains.exposed.sql.ReferenceOption

// --- Definición de Tablas (Exposed) ---

object Artists : UUIDTable("artists") {
    val name = varchar("name", 255)
    val genre = varchar("genre", 100)
}

object Albums : UUIDTable("albums") {
    // PROTECCIÓN CASCADA: RESTRICT evita borrar un artista si tiene álbumes
    val artistId = reference("artist_id", Artists, onDelete = ReferenceOption.RESTRICT)
    val title = varchar("title", 255)
    val releaseYear = integer("release_year")
}

object Tracks : UUIDTable("tracks") {
    // PROTECCIÓN CASCADA: RESTRICT evita borrar un álbum si tiene tracks
    val albumId = reference("album_id", Albums, onDelete = ReferenceOption.RESTRICT)
    val title = varchar("title", 255)
    val durationSeconds = integer("duration_seconds")
}

// --- DTOs (Data Transfer Objects) ---

@Serializable
data class ArtistDTO(val id: String? = null, val name: String, val genre: String)

@Serializable
data class AlbumDTO(val id: String? = null, val artistId: String, val title: String, val releaseYear: Int)

@Serializable
data class TrackDTO(val id: String? = null, val albumId: String, val title: String, val durationSeconds: Int)

@Serializable
data class ErrorResponse(val error: String)