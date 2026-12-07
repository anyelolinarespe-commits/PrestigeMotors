package pe.prestigemotors.config;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import pe.prestigemotors.dao.AutomovilDao;
import pe.prestigemotors.model.Automovil;
import pe.prestigemotors.model.CondicionAutomovil;

/**
 * Carga el catálogo inicial desde src/main/resources/seed/autos.json cada vez que arranca,
 * pero de forma idempotente: solo inserta los vehículos cuyo slug todavía NO existe en la
 * tabla automovil. Así nunca se duplica nada, nunca se pisa lo que hayas editado a mano, y
 * si la tabla quedó "a medias" (por ejemplo, con datos viejos sin condicion = USADO), al
 * reiniciar la app se completan los que falten en vez de quedarse sembrado para siempre.
 * Antes esto se decidía con automovilDao.contar() > 0 (si había UNA sola fila, ya no sembraba
 * nada más), lo que dejaba a AutoSubasta sin vehículos si la tabla tenía filas pero ninguna
 * con condicion = USADO y estado = DISPONIBLE.
 */
@Component
public class DataLoader implements CommandLineRunner {

    private final AutomovilDao automovilDao;
    private final ObjectMapper mapper;

    public DataLoader(AutomovilDao automovilDao, ObjectMapper mapper) {
        this.automovilDao = automovilDao;
        this.mapper = mapper;
    }

    public record AutoSeed(String slug, String nombre, String marca, String modelo, String tipo, String categoria,
                    Integer anio, Integer kilometraje, String color, String motor, String transmision,
                    BigDecimal precio, String imagen, String descripcion, String condicion) {
    }

    @Override
    public void run(String... args) throws IOException {
        List<AutoSeed> semillas;
        try (InputStream in = new ClassPathResource("seed/autos.json").getInputStream()) {
            semillas = mapper.readValue(in, new TypeReference<List<AutoSeed>>() { });
        }

        LocalDate hoy = LocalDate.now();
        List<Automovil> faltantes = new ArrayList<>();
        for (int i = 0; i < semillas.size(); i++) {
            AutoSeed s = semillas.get(i);
            if (automovilDao.buscarPorSlug(s.slug()).isPresent()) {
                continue; // ya existe (sembrado antes o editado a mano): no se toca
            }
            Automovil a = new Automovil();
            a.setSlug(s.slug());
            a.setNombre(s.nombre());
            a.setMarca(s.marca());
            a.setModelo(s.modelo());
            a.setTipo(s.tipo());
            a.setCategoria(s.categoria());
            a.setAnio(s.anio());
            a.setKilometraje(s.kilometraje());
            a.setColor(s.color());
            a.setMotor(s.motor());
            a.setTransmision(s.transmision());
            a.setPrecio(s.precio());
            a.setImagen(s.imagen());
            a.setDescripcion(s.descripcion());
            a.setCondicion(s.condicion() == null
                    ? CondicionAutomovil.NUEVO
                    : CondicionAutomovil.valueOf(s.condicion()));
            a.setFechaIngreso(hoy.minusDays(i)); // el primero del JSON es el más reciente
            faltantes.add(a);
        }

        if (faltantes.isEmpty()) {
            System.out.println(">> Catálogo: no hay vehículos nuevos que sembrar (todos los slugs ya existen).");
            return;
        }
        automovilDao.guardarTodos(faltantes);
        System.out.println(">> Catálogo: se sembraron " + faltantes.size() + " vehículo(s) nuevo(s) del seed.");
    }
}
