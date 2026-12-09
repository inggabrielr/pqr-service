package com.taller.pqr;

import jakarta.enterprise.context.ApplicationScoped;

import java.security.SecureRandom;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Lógica de negocio: devuelve un mensaje elegido al azar del catálogo
 * para la PQR consultada.
 */
@ApplicationScoped
public class PqrService {

    //El fin de este dato es hacer un cambio y probar que CI/CD completo, ver el cambio en la respuesta del servicio
    public static final String DATO_DE_PRUEBA = " | DATO-PRUEBA-1";

    /** Catálogo de respuestas. %s se reemplaza por el id de la PQR. */
    static final List<String> MENSAJES = List.of(
            "Su PQR %s fue radicada exitosamente y se encuentra en revisión.",
            "La PQR %s fue asignada a un asesor especializado.",
            "Su PQR %s está en análisis; recibirá respuesta en un plazo máximo de 15 días hábiles.",
            "La PQR %s requiere información adicional. Por favor revise su correo electrónico.",
            "Su PQR %s fue resuelta a su favor. Le enviaremos el detalle por correo.",
            "La PQR %s fue escalada al área de calidad para su seguimiento.",
            "Su PQR %s se encuentra en validación de documentos.",
            "La PQR %s fue cerrada. Gracias por ayudarnos a mejorar.",
            "Su PQR %s fue trasladada al área competente para su gestión.",
            "La PQR %s tiene una respuesta disponible en el portal de clientes.",
            "Su PQR %s está en revisión final. Le avisaremos cuando la respuesta esté disponible."
    );

    private final RandomGenerator random;

    public PqrService() {
        this(new SecureRandom());
    }

    /** Constructor para pruebas: permite inyectar un generador con semilla fija. */
    PqrService(RandomGenerator random) {
        this.random = random;
    }

    public PqrResponse consultar(String id) {
        String plantilla = MENSAJES.get(random.nextInt(MENSAJES.size()));
        plantilla += DATO_DE_PRUEBA;
        return new PqrResponse(id, plantilla.formatted(id));
    }
}
