package com.example.rinconsur.data.remoto

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiAutenticacion {

    @POST("api/auth/login")
    suspend fun entrar(@Body peticion: PeticionLogin): Response<RespuestaLogin>

    @GET("api/auth/preguntas")
    suspend fun preguntas(): Response<okhttp3.ResponseBody>

    @GET("api/auth/preguntas/{rut}")
    suspend fun preguntasDe(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("rut") rut: String
    ): Response<List<Int>>

    @POST("api/auth/recuperar")
    suspend fun recuperar(
        @Body cuerpo: CuerpoRecuperacion
    ): Response<Unit>

    @retrofit2.http.PUT("api/auth/preguntas")
    suspend fun guardarPreguntas(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Body cuerpo: CuerpoPreguntas
    ): Response<Unit>

    @retrofit2.http.PUT("api/auth/clave")
    suspend fun cambiarClave(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Body peticion: PeticionCambioClave
    ): Response<okhttp3.ResponseBody>
}

interface ApiUsuarios {

    @POST("api/usuarios")
    suspend fun crear(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Body peticion: PeticionUsuarioNueva
    ): Response<UsuarioCreadoRemoto>

    @retrofit2.http.PATCH("api/usuarios/{id}")
    suspend fun editar(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("id") id: Int,
        @Body cuerpo: CuerpoEditarUsuario
    ): Response<UsuarioRemoto>

    @GET("api/usuarios/padron")
    suspend fun padron(
        @retrofit2.http.Header("Authorization") autorizacion: String
    ): Response<List<UsuarioRemoto>>

    @GET("api/usuarios")
    suspend fun lista(@retrofit2.http.Header("Authorization") autorizacion: String): Response<List<UsuarioRemoto>>

    @GET("api/usuarios/roles")
    suspend fun roles(@retrofit2.http.Header("Authorization") autorizacion: String): Response<List<RolRemoto>>

    @GET("api/usuarios/observadores")
    suspend fun observadores(
        @retrofit2.http.Header("Authorization") autorizacion: String
    ): Response<List<UsuarioRemoto>>
}

interface ApiCatalogos {

    @GET("api/catalogos/accesos")
    suspend fun accesos(@retrofit2.http.Header("Authorization") autorizacion: String): Response<List<AccesoRemoto>>

    @GET("api/catalogos/bloques")
    suspend fun bloques(@retrofit2.http.Header("Authorization") autorizacion: String): Response<List<BloqueRemoto>>

    @GET("api/catalogos/rangos")
    suspend fun rangos(@retrofit2.http.Header("Authorization") autorizacion: String): Response<List<CatalogoRemoto>>

    @GET("api/catalogos/companias")
    suspend fun companias(@retrofit2.http.Header("Authorization") autorizacion: String): Response<List<CatalogoRemoto>>

    @GET("api/catalogos/clasificaciones")
    suspend fun clasificaciones(@retrofit2.http.Header("Authorization") autorizacion: String): Response<List<CatalogoRemoto>>
}

data class BloqueCargadoRemoto(
    val idBloque: Int = 0,
    val ingresos: Int = 0,
    val boletas: Int = 0,
    val detalle: Map<Int, Int>? = null
)

data class CargaRemota(
    val fecha: String = "",
    val bloques: List<BloqueCargadoRemoto> = emptyList()
)

interface ApiMedicion {

    @GET("api/carga/{fecha}")
    suspend fun carga(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("fecha") fecha: String
    ): Response<CargaRemota>

    @GET("api/eventos")
    suspend fun eventos(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Query("fecha") fecha: String
    ): Response<List<EventoRemoto>>

    @POST("api/eventos")
    suspend fun registrarEvento(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Body cuerpo: CuerpoEvento
    ): Response<EventoRemoto>

    @retrofit2.http.DELETE("api/eventos/{codigo}")
    suspend fun anularEvento(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("codigo") codigo: String,
        @retrofit2.http.Query("motivo") motivo: String
    ): Response<EventoRemoto>

    @retrofit2.http.DELETE("api/sesiones/{id}")
    suspend fun eliminarSesion(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("id") id: Long
    ): Response<Unit>

    @GET("api/indicadores/pendientes/{fecha}")
    suspend fun pendientes(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("fecha") fecha: String
    ): Response<List<PendienteRemoto>>

    @GET("api/metas/{anio}/{mes}")
    suspend fun meta(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("anio") anio: Int,
        @Path("mes") mes: Int
    ): Response<MetaRemota>

    @retrofit2.http.PUT("api/metas/{anio}/{mes}")
    suspend fun guardarMeta(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("anio") anio: Int,
        @Path("mes") mes: Int,
        @Body cuerpo: Map<String, Double>
    ): Response<MetaRemota>

    @retrofit2.http.PUT("api/carga/{fecha}")
    suspend fun guardarCarga(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("fecha") fecha: String,
        @Body cuerpo: CuerpoCarga
    ): Response<CargaRemota>

    @GET("api/sesiones")
    suspend fun sesionesDelDia(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @retrofit2.http.Query("fecha") fecha: String
    ): Response<List<SesionRemota>>

    @POST("api/sesiones")
    suspend fun programar(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Body peticion: PeticionSesionNueva
    ): Response<SesionRemota>

    @GET("api/indicadores/supervisores")
    suspend fun supervisores(
        @retrofit2.http.Header("Authorization") autorizacion: String
    ): Response<List<SupervisorRemoto>>

    @GET("api/indicadores/personal")
    suspend fun personal(
        @retrofit2.http.Header("Authorization") autorizacion: String
    ): Response<List<PersonalRemoto>>

    @retrofit2.http.PATCH("api/sesiones/{id}/cerrar")
    suspend fun cerrar(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("id") idSesion: Int,
        @Body cuerpo: Map<String, String> = emptyMap()
    ): Response<SesionRemota>

    @GET("api/sesiones/{id}")
    suspend fun porId(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("id") idSesion: Int
    ): Response<SesionRemota>

    @retrofit2.http.PATCH("api/sesiones/{id}")
    suspend fun editar(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("id") idSesion: Int,
        @Body peticion: PeticionEditarSesion
    ): Response<SesionRemota>

    @retrofit2.http.PATCH("api/sesiones/{id}/iniciar")
    suspend fun iniciar(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("id") idSesion: Int,
        @Body cuerpo: Map<String, String> = emptyMap()
    ): Response<SesionRemota>

    @POST("api/registros")
    suspend fun registrar(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Body peticion: PeticionRegistro
    ): Response<RegistroRemoto>

    @retrofit2.http.PATCH("api/registros/{id}/anular")
    suspend fun anularRegistro(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("id") idRegistro: Int,
        @Body cuerpo: Map<String, String>
    ): Response<Any>

    @GET("api/sesiones/por-validar")
    suspend fun porValidar(
        @retrofit2.http.Header("Authorization") autorizacion: String
    ): Response<List<SesionRemota>>

    @retrofit2.http.PATCH("api/sesiones/{id}/validar")
    suspend fun validar(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("id") idSesion: Int,
        @Body cuerpo: Map<String, String> = emptyMap()
    ): Response<SesionRemota>

    @retrofit2.http.PATCH("api/sesiones/{id}/rechazar")
    suspend fun rechazar(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("id") idSesion: Int,
        @Body cuerpo: Map<String, String>
    ): Response<SesionRemota>

    @GET("api/indicadores/reporte/{fecha}")
    suspend fun reporte(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("fecha") fecha: String
    ): Response<ReporteRemoto>

    @GET("api/indicadores/medicion")
    suspend fun medicionDelPeriodo(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @retrofit2.http.Query("tipoDia") tipoDia: String,
        @retrofit2.http.Query("desde") desde: String?,
        @retrofit2.http.Query("hasta") hasta: String?
    ): Response<MedicionRemota>

    @GET("api/indicadores/{fecha}/accesos")
    suspend fun accesosDelDia(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("fecha") fecha: String
    ): Response<List<AccesoMedidoRemoto>>

    @GET("api/indicadores/accesos")
    suspend fun accesosDelTipo(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @retrofit2.http.Query("tipoDia") tipoDia: String,
        @retrofit2.http.Query("desde") desde: String?,
        @retrofit2.http.Query("hasta") hasta: String?
    ): Response<List<AccesoMedidoRemoto>>

    @GET("api/indicadores")
    suspend fun indicadoresDelTipo(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @retrofit2.http.Query("tipoDia") tipoDia: String,
        @retrofit2.http.Query("desde") desde: String?,
        @retrofit2.http.Query("hasta") hasta: String?
    ): Response<IndicadorRemoto>

    @GET("api/indicadores/{fecha}")
    suspend fun indicadorDelDia(
        @retrofit2.http.Header("Authorization") autorizacion: String,
        @Path("fecha") fecha: String
    ): Response<IndicadorRemoto>
}

data class PeticionLogin(val rut: String, val clave: String)

data class PeticionCambioClave(val claveNueva: String)

data class RespuestaLogin(val token: String?, val usuario: UsuarioRemoto?)

data class UsuarioRemoto(
    val id: Int?,
    val rut: String?,
    val nombre: String?,
    val cargo: String?,
    val rol: String?,
    val correo: String?,
    val telefono: String?,
    val genero: String?,
    val activo: Boolean?,
    val debeCambiarClave: Boolean?,
    val nombres: String? = null,
    val apellidoPaterno: String? = null
)

data class PeticionUsuarioNueva(
    val rut: String,
    val nombres: String,
    val apellidoPaterno: String,
    val apellidoMaterno: String?,
    val correo: String,
    val telefono: String?,
    val genero: String,
    val rol: String
)

data class UsuarioCreadoRemoto(
    val usuario: UsuarioRemoto?,
    val codigoTemporal: String?
)

data class AccesoRemoto(
    val id: Int?,
    val codigo: String?,
    val nombre: String?,
    val ubicacion: String?,
    val observacion: String?
)

data class BloqueRemoto(
    val id: Int?,
    val horaInicio: String?,
    val horaFin: String?
)

data class PeticionEditarSesion(
    val idAcceso: Int,
    val horaInicio: String,
    val horaFin: String,
    val idObservador: Int,
    val observadorNombre: String?
)

data class SupervisorRemoto(
    val idSupervisor: Int?,
    val programadas: Long?,
    val pendientes: Long?,
    val validadas: Long?,
    val rechazadas: Long?
)

data class PersonalRemoto(
    val idObservador: Int?,
    val observador: String?,
    val sesiones: Long?,
    val cerradas: Long?,
    val validadas: Long?,
    val rechazadas: Long?,
    val registros: Long?,
    val transito: Long?,
    val ultimaFecha: String?
)

data class SesionRemota(
    val id: Int?,
    val codigo: String?,
    val idAcceso: Int?,
    val idBloque: Int?,
    val fecha: String?,
    val horaInicio: String?,
    val horaFin: String?,
    val estado: String?,
    val observador: String?,
    val idObservador: Int?,
    val inicioReal: String?,
    val finReal: String?,
    val registros: Long?
)

data class IndicadorRemoto(
    val desde: String?,
    val hasta: String?,
    val tipoDia: String?,
    val ingresos: Long?,
    val transacciones: Long?,
    val conversionBruta: Double?,
    val dia: String?,
    val transito: Double?,
    val medidos: Int?,
    val sinInformacion: Int?
)

data class AccesoMedidoRemoto(
    val idAcceso: Int = 0,
    val ingresos: Long = 0,
    val transito: Long? = null,
    val origen: String = ""
)

data class PeticionRegistro(
    val idSesion: Int,
    val idClasificacion: Int,
    val idRango: Int,
    val idTipoCompania: Int,
    val comprasOtraTienda: Boolean,
    val idAccesoDestino: Int?,
    val fechaHora: String?,
    val uuidCliente: String?
)

data class RegistroRemoto(
    val id: Int?,
    val idSesion: Int?,
    val fechaHora: String?,
    val anulado: Boolean?
)

data class PeticionSesionNueva(
    val idAcceso: Int,
    val fecha: String,
    val horaInicio: String,
    val horaFin: String,
    val idObservador: Int,
    val observadorNombre: String?
)

data class EventoRemoto(
    val id: Int = 0,
    val codigo: String = "",
    val fechaInicio: String = "",
    val fechaFin: String = "",
    val idTipoEvento: Int = 0,
    val idAcceso: Int? = null,
    val descripcion: String = "",
    val idUsuarioRegistra: Int = 0,
    val anulado: Boolean = false,
    val motivoAnulacion: String? = null
)

data class MedicionRemota(
    val personas: Long?,
    val bloques: Int?,
    val dias: Int?,
    val sesionesValidadas: Int?
)
