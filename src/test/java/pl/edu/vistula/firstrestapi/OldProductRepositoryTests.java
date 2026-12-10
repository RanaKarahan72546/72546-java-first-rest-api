package pl.edu.vistula.firstrestapi;

import org.junit.jupiter.api.Test;
import pl.edu.vistula.firstrestapi.product.domain.Product;
import pl.edu.vistula.firstrestapi.product.repository.OldProductRepository;

import static org.assertj.core.api.Assertions.assertThat;

class OldProductRepositoryTests {

    @Test
    void mapVersionKeepsTheIdWhenUpdatingAndSupportsDeletion() {
        OldProductRepository repository = new OldProductRepository();
        Product first = repository.save(new Product("First"));
        long firstId = first.getId();
        Product second = repository.save(new Product("Second"));
        first.setName("Updated");
        repository.save(first);
        assertThat(first.getId()).isEqualTo(firstId);
        assertThat(repository.findAll()).hasSize(2);
        assertThat(repository.findById(firstId).orElseThrow().getName()).isEqualTo("Updated");
        assertThat(second.getId()).isGreaterThan(firstId);
        repository.deleteById(firstId);
        assertThat(repository.findById(firstId)).isEmpty();
        assertThat(repository.findAll()).hasSize(1);
    }
}
