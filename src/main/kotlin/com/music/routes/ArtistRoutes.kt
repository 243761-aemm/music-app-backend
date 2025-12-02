package com.music.routes

import com.music.models.ArtistDTO
import com.music.models.Artists
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq // Importante para deleteWhere
import org.jetbrains.exposed.sql.transactions.transaction
import java.util.UUID

fun Route.artistRoutes() {
    route("/artists") {
        // Crear
        post {
            val dto = call.receive<ArtistDTO>()
            val newId = transaction {
                Artists.insertAndGetId {
                    it[name] = dto.name
                    it[genre] = dto.genre
                }
            }
            call.respond(HttpStatusCode.Created, dto.copy(id = newId.toString()))
        }

        // Leer todos
        get {
            val artists = transaction {
                Artists.selectAll().map {
                    ArtistDTO(it[Artists.id].toString(), it[Artists.name], it[Artists.genre])
                }
            }
            call.respond(artists)
        }

        // Leer uno
        get("/{id}") {
            val id = UUID.fromString(call.parameters["id"])
            val artist = transaction {
                Artists.select { Artists.id eq id }.singleOrNull()?.let {
                    ArtistDTO(it[Artists.id].toString(), it[Artists.name], it[Artists.genre])
                }
            }
            if (artist != null) call.respond(artist) else call.respond(HttpStatusCode.NotFound)
        }
    }
}