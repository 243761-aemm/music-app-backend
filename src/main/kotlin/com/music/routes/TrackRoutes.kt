package com.music.routes

import com.music.models.TrackDTO
import com.music.models.Tracks
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.UUID

fun Route.trackRoutes() {
    route("/tracks") {
        // CREAR (POST)
        post {
            val dto = call.receive<TrackDTO>()
            val newId = transaction {
                Tracks.insertAndGetId {
                    it[albumId] = UUID.fromString(dto.albumId)
                    it[title] = dto.title
                    it[durationSeconds] = dto.durationSeconds
                }
            }
            call.respond(HttpStatusCode.Created, dto.copy(id = newId.toString()))
        }

        // LEER TODOS (GET)
        get {
            val tracks = transaction {
                Tracks.selectAll().map {
                    TrackDTO(
                        it[Tracks.id].toString(),
                        it[Tracks.albumId].toString(),
                        it[Tracks.title],
                        it[Tracks.durationSeconds]
                    )
                }
            }
            call.respond(tracks)
        }

        // LEER UNO (GET ID)
        get("/{id}") {
            val idStr = call.parameters["id"]
            if (idStr == null) {
                call.respond(HttpStatusCode.BadRequest, "Falta el ID")
                return@get
            }

            try {
                val id = UUID.fromString(idStr)
                val track = transaction {
                    Tracks.select { Tracks.id eq id }.singleOrNull()?.let {
                        TrackDTO(
                            it[Tracks.id].toString(),
                            it[Tracks.albumId].toString(),
                            it[Tracks.title],
                            it[Tracks.durationSeconds]
                        )
                    }
                }
                if (track != null) call.respond(track) else call.respond(HttpStatusCode.NotFound)
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, "ID inválido")
            }
        }

        // ACTUALIZAR (PUT) - CORREGIDO
        put("/{id}") {
            val idStr = call.parameters["id"]
            if (idStr == null) {
                call.respond(HttpStatusCode.BadRequest, "Falta el ID")
                return@put
            }

            try {
                val id = UUID.fromString(idStr)
                val dto = call.receive<TrackDTO>()

                // Corrección 1: transaction<Int> para que sepa qué tipo devuelve
                val updated = transaction<Int> {
                    // Corrección 2: Usamos 'stmt' para evitar el error con 'it'
                    Tracks.update({ Tracks.id eq id }) { stmt ->
                        stmt[Tracks.albumId] = UUID.fromString(dto.albumId)
                        stmt[Tracks.title] = dto.title
                        stmt[Tracks.durationSeconds] = dto.durationSeconds
                    }
                }

                if (updated > 0) {
                    call.respond(HttpStatusCode.OK, dto.copy(id = id.toString()))
                } else {
                    call.respond(HttpStatusCode.NotFound)
                }
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, "Formato de ID inválido")
            }
        }

        // ELIMINAR (DELETE)
        delete("/{id}") {
            val idStr = call.parameters["id"]
            if (idStr == null) {
                call.respond(HttpStatusCode.BadRequest, "Falta el ID")
                return@delete
            }

            try {
                val id = UUID.fromString(idStr)
                // Corrección 3: transaction<Int> para evitar error de inferencia
                val deleted = transaction<Int> {
                    Tracks.deleteWhere { Tracks.id eq id }
                }

                if (deleted > 0) call.respond(HttpStatusCode.NoContent)
                else call.respond(HttpStatusCode.NotFound)
            } catch (e: IllegalArgumentException) {
                call.respond(HttpStatusCode.BadRequest, "ID inválido")
            }
        }
    }
}