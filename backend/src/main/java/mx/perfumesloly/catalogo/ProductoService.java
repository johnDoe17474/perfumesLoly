package mx.perfumesloly.catalogo;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import mx.perfumesloly.catalogo.dto.ProductoDtos.*;
import mx.perfumesloly.comun.DatoInvalidoException;
import mx.perfumesloly.comun.NoEncontradoException;
import mx.perfumesloly.comun.Pagina;

@Service
public class ProductoService {

    /** Umbral de stock bajo por defecto. Pendiente de decidir; valor propuesto en reglas de negocio §6. */
    static final int STOCK_MINIMO_POR_DEFECTO = 5;

    private final ProductoRepository productos;

    public ProductoService(ProductoRepository productos) {
        this.productos = productos;
    }

    @Transactional(readOnly = true)
    public Pagina<ProductoPublicoResponse> catalogoPublico(TipoProducto tipo, String familia, String ocasion,
                                                          String temporada, String texto, Pageable pagina) {
        return Pagina.de(productos.buscarPublico(tipo, vacioANull(familia), vacioANull(ocasion),
                vacioANull(temporada), vacioANull(texto), pagina), ProductoPublicoResponse::de);
    }

    @Transactional(readOnly = true)
    public ProductoPublicoResponse fichaPublica(Long id) {
        Producto producto = buscar(id);
        if (!producto.isActivo()) {
            throw new NoEncontradoException("Producto", id); // un inactivo no existe para el público
        }
        return ProductoPublicoResponse.de(producto);
    }

    @Transactional(readOnly = true)
    public Pagina<ProductoResponse> listar(String texto, Boolean activo, Pageable pagina) {
        return Pagina.de(productos.buscarInterno(vacioANull(texto), activo, pagina), ProductoResponse::de);
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtener(Long id) {
        return ProductoResponse.de(buscar(id));
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest datos) {
        Producto producto = new Producto();
        copiar(datos, producto);
        return ProductoResponse.de(productos.save(producto));
    }

    @Transactional
    public ProductoResponse editar(Long id, ProductoRequest datos) {
        Producto producto = buscar(id);
        copiar(datos, producto);
        return ProductoResponse.de(producto);
    }

    @Transactional
    public ProductoResponse cambiarActivo(Long id, boolean activo) {
        Producto producto = buscar(id);
        producto.setActivo(activo);
        return ProductoResponse.de(producto);
    }

    /** Usado por otros módulos (inventario, ventas) para obtener la entidad. */
    public Producto buscar(Long id) {
        return productos.findById(id).orElseThrow(() -> new NoEncontradoException("Producto", id));
    }

    private void copiar(ProductoRequest d, Producto p) {
        p.setNombre(d.nombre());
        p.setMarca(d.marca());
        p.setTipo(d.tipo());
        p.setPresentacionMl(d.presentacionMl());
        p.setPrecio(d.precio());
        p.setStockMinimo(d.stockMinimo() == null ? STOCK_MINIMO_POR_DEFECTO : d.stockMinimo());
        p.setFamiliaOlfativa(d.familiaOlfativa());
        p.setNotasSalida(d.notasSalida());
        p.setNotasCorazon(d.notasCorazon());
        p.setNotasFondo(d.notasFondo());
        p.setSimilarA(d.similarA());
        p.setOcasion(d.ocasion());
        p.setTemporada(d.temporada());
        p.setDescripcion(d.descripcion());
        p.cambiarImagenes(imagenes(d));
        p.setProductoOriginal(original(d));
    }

    /** Un decant puede apuntar a su original; un original no puede apuntar a nada. */
    private Producto original(ProductoRequest d) {
        if (d.productoOriginalId() == null) {
            return null;
        }
        if (d.tipo() != TipoProducto.DECANT) {
            throw new DatoInvalidoException("productoOriginalId", "solo aplica a productos DECANT");
        }
        Producto original = buscar(d.productoOriginalId());
        if (original.getTipo() != TipoProducto.ORIGINAL) {
            throw new DatoInvalidoException("productoOriginalId", "debe ser un producto ORIGINAL");
        }
        return original;
    }

    /**
     * Galería a guardar. Si llega {@code imagenes} manda esa lista (sin espacios ni repetidas);
     * si no, un cliente anterior que solo envía {@code imagenUrl} sigue funcionando con esa única foto.
     */
    private static List<String> imagenes(ProductoRequest d) {
        if (d.imagenes() != null) {
            return d.imagenes().stream().map(String::trim).distinct().toList();
        }
        String unica = vacioANull(d.imagenUrl());
        return unica == null ? List.of() : List.of(unica);
    }

    private static String vacioANull(String texto) {
        return StringUtils.hasText(texto) ? texto.trim() : null;
    }
}
