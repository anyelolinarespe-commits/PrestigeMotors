package pe.prestigemotors.dao;

import java.util.List;
import java.util.Optional;

import pe.prestigemotors.model.Automovil;

public interface AutomovilDao extends GenericDao<Automovil, Long> {

    Optional<Automovil> buscarPorSlug(String slug);

    /**
     * Catálogo de AutoSubasta: vehículos USADOS en estado DISPONIBLE que cumplen el filtro (sin ordenar).
     * Los vehículos NUEVOS (0 km) se muestran aparte, en la página principal.
     */
    List<Automovil> buscarDisponibles(FiltroAutomovil filtro);
}
