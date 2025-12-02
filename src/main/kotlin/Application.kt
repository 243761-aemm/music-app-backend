package com.music

import com.music.config.DatabaseFactory
import com.music.models.ErrorResponse
import com.music.routes.albumRoutes
import com.music.routes.artistRoutes
import com.music.routes.trackRoutes
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.postgresql.util.PSQLException

fun main() {
    embeddedServer(Netty, port = 8080, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

fun Application.module() {
    // 1. Configuración de Serialización (JSON)
    install(ContentNegotiation) {
        json()
    }

    // 2. Manejo de Errores Global (Importante para protección de cascada)
    install(StatusPages) {
        exception<PSQLException> { call, cause ->
            // SQLState 23503: Foreign Key Violation (RESTRICT)
            if (cause.sqlState == "23503") {
                call.respond(
                    HttpStatusCode.Conflict,
                    ErrorResponse("No se puede eliminar: El elemento tiene registros dependientes (Albumes o Tracks asociados).")
                )
            } else {
                call.respond(
                    HttpStatusCode.InternalServerError,
                    ErrorResponse("Error de base de datos: ${cause.message}")
                )
            }
        }
        exception<Throwable> { call, cause ->
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse("Error inesperado: ${cause.localizedMessage}")
            )
        }
    }

    // 3. Inicializar Base de Datos
    DatabaseFactory.init()

    // 4. Registrar Rutas
    routing {
        route("/api") {
            artistRoutes()
            albumRoutes()
            trackRoutes()
        }
    }
}