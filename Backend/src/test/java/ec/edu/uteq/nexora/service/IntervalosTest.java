package ec.edu.uteq.nexora.service;

import static org.assertj.core.api.Assertions.assertThat;

import ec.edu.uteq.nexora.service.DisponibilidadService.Intervalo;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Cálculo de los intervalos libres (RF-08 b, RF-10), sin base de datos. */
class IntervalosTest {
    private static final LocalDate DIA = LocalDate.of(2030, 1, 7);
    private static final LocalDateTime ANTES = DIA.minusDays(1).atStartOfDay();

    private static LocalDateTime hora(String hora) {
        return LocalDateTime.parse(DIA + "T" + hora);
    }

    private static List<Intervalo> lista(String... rangos) {
        return Stream.of(rangos).map(r -> r.split("-"))
                .map(r -> new Intervalo(hora(r[0]), hora(r[1]))).toList();
    }

    private static List<Intervalo> generar(List<Intervalo> franjas, List<Intervalo> ocupados, int minutos,
                                           LocalDateTime ahora) {
        return DisponibilidadService.generar(franjas, ocupados, Duration.ofMinutes(minutos), ahora);
    }

    @Test
    void treintaYCuarentaYCincoMinutosDanIntervalosDistintos() {
        List<Intervalo> franja = lista("08:00-10:00");
        assertThat(generar(franja, List.of(), 30, ANTES))
                .isEqualTo(lista("08:00-08:30", "08:30-09:00", "09:00-09:30", "09:30-10:00"));
        assertThat(generar(franja, List.of(), 45, ANTES)).isEqualTo(lista("08:00-08:45", "08:45-09:30"));
    }

    @Test
    void sigueDesdeElFinDeLoOcupadoYNoOfreceLoQueNoCabe() {
        assertThat(generar(lista("08:00-10:00"), lista("08:30-09:15"), 30, ANTES))
                .isEqualTo(lista("08:00-08:30", "09:15-09:45"));
        assertThat(generar(lista("08:00-10:00"), lista("08:10-09:45"), 30, ANTES)).isEmpty();
        assertThat(generar(lista("08:00-08:20"), List.of(), 30, ANTES)).isEmpty();
    }

    @Test
    void soportaOcupadosCruzadosYBloqueosMasLargosQueLaFranja() {
        assertThat(generar(lista("08:00-10:00"), lista("08:00-09:30", "08:15-08:45", "09:00-09:30"), 30, ANTES))
                .isEqualTo(lista("09:30-10:00"));
        assertThat(generar(lista("08:00-10:00", "14:00-15:00"), lista("06:00-14:30"), 30, ANTES))
                .isEqualTo(lista("14:30-15:00"));
        assertThat(generar(lista("08:00-10:00"),
                List.of(new Intervalo(ANTES, DIA.plusDays(3).atStartOfDay())), 30, ANTES)).isEmpty();
    }

    @Test
    void noUneFranjasContiguas() {
        assertThat(generar(lista("08:00-08:45", "08:45-09:30"), List.of(), 30, ANTES))
                .isEqualTo(lista("08:00-08:30", "08:45-09:15"));
    }

    @Test
    void quitaLasHorasPasadasSinMoverLasDemas() {
        assertThat(generar(lista("08:00-10:00"), List.of(), 30, hora("08:40")))
                .isEqualTo(lista("09:00-09:30", "09:30-10:00"));
        assertThat(generar(lista("08:00-10:00"), List.of(), 30, hora("09:30"))).isEqualTo(lista("09:30-10:00"));
        assertThat(generar(lista("08:00-10:00"), List.of(), 30, hora("10:00"))).isEmpty();
    }

    @Test
    void terminaAunqueLaFranjaLlegueAlFinalDelDia() {
        assertThat(generar(lista("23:00-23:59"), List.of(), 30, ANTES)).isEqualTo(lista("23:00-23:30"));
        assertThat(generar(lista("00:00-23:59"), List.of(), 1440, ANTES)).isEmpty();
    }
}
