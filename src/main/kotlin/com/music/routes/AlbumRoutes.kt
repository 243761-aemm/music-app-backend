package com.music.routes

import com.music.models.AlbumDTO
import com.music.models.Albums
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq // Importante para deleteWhere
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.UUID

fun Route.albumRoutes() {
    route("/albums") {
        post {
            val dto = call.receive<AlbumDTO>()
            val newId = transaction {
                Albums.insertAndGetId {
                    it[artistId] = UUID.fromString(dto.artistId)
                    it[title] = dto.title
                    it[releaseYear] = dto.releaseYear
                }
            }
            call.respond(HttpStatusCode.Created, dto.copy(id = newId.toString()))
        }

        get {
            val albums = transaction {
                Albums.selectAll().map {
                    AlbumDTO(it[Albums.id].toString(), it[Albums.artistId].toString(), it[Albums.title], it[Albums.releaseYear])
                }
            }
            call.respond(albums)
        }

        get("/{id}") {
            val id = UUID.fromString(call.parameters["id"])
            val album = transaction {
                Albums.select { Albums.id eq id }.singleOrNull()?.let {
                    AlbumDTO(it[Albums.id].toString(), it[Albums.artistId].toString(), it[Albums.title], it[Albums.releaseYear])
                }
            }
            if (album != null) call.respond(album) else call.respond(HttpStatusCode.NotFound)
        }

        put("/{id}") {
            val id = UUID.fromString(call.parameters["id"])
            val dto = call.receive<AlbumDTO>()
            val updated = transaction {
                Albums.update({ Albums.id eq id }) {
                    // CORRECCIÓN: Usar Albums.artistId, Albums.title, etc.
                    it[Albums.artistId] = UUID.fromString(dto.artistId)
                    it[Albums.title] = dto.title
                    it[Albums.releaseYear] = dto.releaseYear
                }
            }
            if (updated > 0) call.respond(HttpStatusCode.OK, dto.copy(id = id.toString()))
            else call.respond(HttpStatusCode.NotFound)
        }

        delete("/{id}") {
            val id = UUID.fromString(call.parameters["id"])
            val deleted = transaction {
                Albums.deleteWhere { Albums.id eq id }
            }
            if (deleted > 0) call.respond(HttpStatusCode.NoContent)
            else call.respond(HttpStatusCode.NotFound)
        }
    }
}