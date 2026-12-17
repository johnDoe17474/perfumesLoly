-- Varias fotos por producto (galería de la ficha), en orden.
-- La primera foto (orden 0) es la principal. La columna producto.imagen_url se conserva y siempre guarda esa
-- foto principal, para que lo que ya leía imagen_url siga funcionando (ver ADR-014).
CREATE TABLE producto_imagen (
    producto_id BIGINT NOT NULL,
    orden       INT NOT NULL,
    url         VARCHAR(500) NOT NULL,
    PRIMARY KEY (producto_id, orden),
    CONSTRAINT fk_producto_imagen_producto FOREIGN KEY (producto_id) REFERENCES producto (id) ON DELETE CASCADE
);

-- Los productos que ya tenían foto la conservan como foto principal.
INSERT INTO producto_imagen (producto_id, orden, url)
SELECT id, 0, imagen_url
FROM producto
WHERE imagen_url IS NOT NULL AND imagen_url <> '';
