package pl.edu.vistula.firstrestapi.product.repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import pl.edu.vistula.firstrestapi.product.domain.Product;

public class OldProductRepository {

    private final Map<Long, Product> map = new HashMap<>();
    private long counter = 1;

    public Product save(Product entity) {
        if (entity.getId() == null) {
            entity.setId(counter++);
        }
        map.put(entity.getId(), entity);
        return entity;
    }

    public Optional<Product> findById(Long id) {
        return Optional.ofNullable(map.get(id));
    }

    public List<Product> findAll() {
        return new ArrayList<>(map.values());
    }

    public void deleteById(Long id) {
        map.remove(id);
    }
}
