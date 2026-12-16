package com.medidores.api;

import com.medidores.api.dto.auth.LoginRequest;
import com.medidores.api.dto.auth.LoginResponse;
import com.medidores.api.dto.cliente.ClienteHistorialResponse;
import com.medidores.api.dto.cliente.ClienteRequest;
import com.medidores.api.dto.cliente.ClienteResponse;
import com.medidores.api.dto.cliente.ReporteMensualResponse;
import com.medidores.api.dto.medidor.MedidorRequest;
import com.medidores.api.dto.medidor.MedidorResponse;
import com.medidores.api.dto.periodo.PeriodoRequest;
import com.medidores.api.dto.periodo.PeriodoResponse;
import com.medidores.api.dto.ruta.CrearRutaRequest;
import com.medidores.api.dto.ruta.RutaDetalleResponse;
import com.medidores.api.dto.sync.LecturaOfflineRequest;
import com.medidores.api.dto.sync.MiRutaOfflineResponse;
import com.medidores.api.dto.sync.SyncLecturasBatchRequest;
import com.medidores.api.dto.sync.SyncLecturasBatchResponse;
import com.medidores.api.dto.sync.SyncLecturasBatchResponse.EstadoSync;
import com.medidores.api.model.enums.EstadoMedidor;
import com.medidores.api.model.enums.EstadoRuta;
import com.medidores.api.model.enums.RolUsuario;
import com.medidores.api.model.enums.TipoIncidencia;
import com.medidores.api.service.AuthService;
import com.medidores.api.service.ClienteService;
import com.medidores.api.service.MedidorService;
import com.medidores.api.service.PeriodoService;
import com.medidores.api.service.RutaService;
import com.medidores.api.service.SyncService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SyncFlowIntegrationTest {

    @Autowired
    private AuthService authService;
    @Autowired
    private ClienteService clienteService;
    @Autowired
    private MedidorService medidorService;
    @Autowired
    private PeriodoService periodoService;
    @Autowired
    private RutaService rutaService;
    @Autowired
    private SyncService syncService;

    @Test
    void fullOfflineRouteGpsSyncAndHistoryFlow() {
        // 1. Login admin y lecturador (sembrados por DataInitializer)
        LoginResponse adminLogin = authService.login(new LoginRequest("admin@medidores.local", "Admin123!"));
        LoginResponse lecturadorLogin = authService.login(new LoginRequest("lecturador@medidores.local", "Lecturador123!"));

        assertThat(adminLogin.token()).isNotBlank();
        assertThat(adminLogin.usuario().rol()).isEqualTo(RolUsuario.ADMIN);
        assertThat(lecturadorLogin.usuario().rol()).isEqualTo(RolUsuario.LECTURADOR);

        // 2. Crear cliente y medidor SIN coordenadas GPS iniciales
        String suffix = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        ClienteResponse cliente = clienteService.crear(new ClienteRequest(
                "CLI-" + suffix,
                "María González " + suffix,
                "1712345678",
                "0991234567",
                "Av. Principal 123",
                "Casa esquina portón azul",
                true
        ));

        MedidorResponse medidor = medidorService.crear(new MedidorRequest(
                cliente.id(),
                "MED-" + suffix,
                "Caja en vereda",
                new BigDecimal("1250.00"),
                null,
                null,
                false,
                EstadoMedidor.ACTIVO
        ));
        assertThat(medidor.latitud()).isNull();
        assertThat(medidor.ultimaLectura()).isEqualByComparingTo("1250.00");

        // 3. Crear período único para esta prueba
        int anioPrueba = 2030 + (Math.abs(suffix.hashCode()) % 50);
        int mesPrueba = 1 + (Math.abs(suffix.hashCode()) % 12);
        PeriodoResponse periodo = periodoService.crear(new PeriodoRequest(anioPrueba, mesPrueba, null, null));

        // 4. Asignar ruta al lecturador
        RutaDetalleResponse ruta = rutaService.crear(new CrearRutaRequest(
                periodo.id(),
                lecturadorLogin.usuario().id(),
                "Zona Norte " + suffix,
                List.of(medidor.id())
        ), adminLogin.usuario().id());
        assertThat(ruta.totalMedidores()).isEqualTo(1);
        UUID rutaMedidorId = ruta.medidores().getFirst().rutaMedidorId();

        // 5. Lecturador descarga su ruta offline
        MiRutaOfflineResponse paqueteOffline = syncService.descargarMiRuta(
                lecturadorLogin.usuario().id(), anioPrueba, mesPrueba);
        assertThat(paqueteOffline.rutas()).hasSize(1);
        assertThat(paqueteOffline.rutas().getFirst().medidores()).hasSize(1);
        assertThat(paqueteOffline.rutas().getFirst().medidores().getFirst().lecturaAnterior())
                .isEqualByComparingTo("1250.00");

        // 6. Lecturador sincroniza lectura tomada offline con GPS (1274.50 -> subió 24.50 m3)
        UUID lecturaUuid = UUID.randomUUID();
        LecturaOfflineRequest lecturaReq = new LecturaOfflineRequest(
                lecturaUuid,
                medidor.id(),
                periodo.id(),
                rutaMedidorId,
                new BigDecimal("1274.50"),
                TipoIncidencia.NINGUNA,
                "Lectura normal sin novedad",
                new BigDecimal("-0.180653"),
                new BigDecimal("-78.467834"),
                new BigDecimal("6.50"),
                Instant.now()
        );

        SyncLecturasBatchResponse sync1 = syncService.sincronizarLecturas(
                lecturadorLogin.usuario().id(),
                RolUsuario.LECTURADOR,
                new SyncLecturasBatchRequest(List.of(lecturaReq))
        );

        assertThat(sync1.aceptadas()).isEqualTo(1);
        assertThat(sync1.rechazadas()).isZero();
        assertThat(sync1.resultados().getFirst().estado()).isEqualTo(EstadoSync.ACEPTADA);
        assertThat(sync1.resultados().getFirst().consumoM3()).isEqualByComparingTo("24.50");
        assertThat(sync1.resultados().getFirst().ubicacionMedidorActualizada()).isTrue();

        // 7. Reintento offline con el mismo UUID -> idempotencia total (YA_EXISTIA)
        SyncLecturasBatchResponse sync2 = syncService.sincronizarLecturas(
                lecturadorLogin.usuario().id(),
                RolUsuario.LECTURADOR,
                new SyncLecturasBatchRequest(List.of(lecturaReq))
        );
        assertThat(sync2.yaExistian()).isEqualTo(1);
        assertThat(sync2.aceptadas()).isZero();

        // 8. Verificar auto-georreferenciación y última lectura del medidor
        MedidorResponse medidorActualizado = medidorService.obtenerPorId(medidor.id());
        assertThat(medidorActualizado.ultimaLectura()).isEqualByComparingTo("1274.50");
        assertThat(medidorActualizado.latitud()).isEqualByComparingTo("-0.180653");
        assertThat(medidorActualizado.longitud()).isEqualByComparingTo("-78.467834");

        // 9. Verificar estado COMPLETADA de la ruta
        RutaDetalleResponse rutaActualizada = rutaService.obtenerDetalle(ruta.id());
        assertThat(rutaActualizada.estado()).isEqualTo(EstadoRuta.COMPLETADA);
        assertThat(rutaActualizada.leidos()).isEqualTo(1);

        // 10. Verificar historial mes a mes del cliente y reporte mensual
        ClienteHistorialResponse historial = clienteService.obtenerHistorial(cliente.id());
        assertThat(historial.historial()).hasSize(1);
        assertThat(historial.historial().getFirst().consumoM3()).isEqualByComparingTo("24.50");

        ReporteMensualResponse reporte = clienteService.obtenerReporteMensual(anioPrueba, mesPrueba);
        assertThat(reporte.totalLeidos()).isGreaterThanOrEqualTo(1);
        assertThat(reporte.consumoTotalM3()).isGreaterThanOrEqualTo(new BigDecimal("24.50"));
    }
}
