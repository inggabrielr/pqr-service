package com.taller.pqr;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.core.instrument.distribution.DistributionStatisticConfig;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

/**
 * Configuración de métricas de Micrometer.
 *
 * <p>Por defecto, el tiempo de respuesta HTTP solo registra conteo, suma y máximo.
 * Este filtro activa el histograma (buckets) de {@code http.server.requests} para que
 * Prometheus pueda calcular percentiles, como el p95 del SLO de latencia.</p>
 */
@Singleton
public class ConfiguracionMetricas {

    /** Nombre de la métrica de peticiones HTTP que publica Quarkus (en Prometheus: http_server_requests_seconds). */
    static final String METRICA_HTTP = "http.server.requests";

    @Produces
    @Singleton
    public MeterFilter histogramaLatenciaHttp() {
        return new MeterFilter() {
            @Override
            public DistributionStatisticConfig configure(Meter.Id id, DistributionStatisticConfig config) {
                if (id.getName().startsWith(METRICA_HTTP)) {
                    // Publica los buckets del histograma; el resto de la configuración se conserva.
                    return DistributionStatisticConfig.builder()
                            .percentilesHistogram(true)
                            .build()
                            .merge(config);
                }
                return config;
            }
        };
    }
}