package app.muhimel.daily_accounts_api.repository;

import app.muhimel.daily_accounts_api.entity.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class ProductRepositoryTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:latest");

    @Autowired
    private ProductRepository productRepository;

    @Test
    void test_SaveAndFindByNameReturnsSavedProduct() {
        Product saved = productRepository.save(new Product("Test Egg", "pcs"));

        Optional<Product> found = productRepository.findByName("Test Egg");

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
        assertThat(found.get().getName()).isEqualTo("Test Egg");
        assertThat(found.get().getUnit()).isEqualTo("pcs");
    }

    @Test
    void test_FindByNameReturnsEmptyWhenProductDoesNotExist() {
        productRepository.save(new Product("Test Egg", "pcs"));

        assertThat(productRepository.findByName("Test Rice")).isEmpty();
    }

    @Test
    void test_FindAllByNameStartingWithReturnsOnlyPrefixMatches() {
        productRepository.save(new Product("Test Egg", "pcs"));
        productRepository.save(new Product("Test Eggplant", "pcs"));
        productRepository.save(new Product("Test Rice", "kg"));

        Page<Product> page = productRepository.findAllByNameStartingWithIgnoreCase("Test Eg", PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getContent())
                .extracting(Product::getName)
                .containsExactlyInAnyOrder("Test Egg", "Test Eggplant");
    }

    @Test
    void test_FindAllByNameStartingWithIsCaseInsensitive() {
        productRepository.save(new Product("Test Egg", "pcs"));

        Page<Product> page = productRepository.findAllByNameStartingWithIgnoreCase("test eg", PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent()).extracting(Product::getName).containsExactly("Test Egg");
    }

    @Test
    void test_FindAllByNameStartingWithAppliesPaging() {
        productRepository.save(new Product("Test Egg", "pcs"));
        productRepository.save(new Product("Test Rice", "kg"));

        Page<Product> firstPage = productRepository.findAllByNameStartingWithIgnoreCase("Test Egg", PageRequest.of(0, 1));
        Page<Product> secondPage = productRepository.findAllByNameStartingWithIgnoreCase("Test Egg", PageRequest.of(1, 1));

        assertThat(firstPage.getTotalElements()).isEqualTo(1);
        assertThat(firstPage.getTotalPages()).isEqualTo(1);
        assertThat(firstPage.getNumber()).isZero();
        assertThat(firstPage.getContent()).hasSize(1);
        assertThat(firstPage.getContent().get(0).getName()).isEqualTo("Test Egg");

        assertThat(secondPage.getNumber()).isEqualTo(1);
        assertThat(secondPage.getContent()).isEmpty();
    }

    @Test
    void test_FindAllByNameStartingWithReturnsEmptyPageWhenNoMatch() {
        productRepository.save(new Product("Test Rice", "kg"));

        Page<Product> page = productRepository.findAllByNameStartingWithIgnoreCase("Test Egg", PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isZero();
        assertThat(page.getContent()).isEmpty();
    }

    @Test
    void test_FindAllWithPagingReturnsAllProducts() {
        productRepository.save(new Product("Test Egg", "pcs"));
        productRepository.save(new Product("Test Rice", "kg"));
        productRepository.save(new Product("Test Fish", "kg"));

        Page<Product> page = productRepository.findAll(PageRequest.of(0, 2));

        // Seed data from Flyway V1 also exists, so only assert relative to the saved rows.
        assertThat(page.getTotalElements()).isGreaterThanOrEqualTo(3);
        assertThat(page.getTotalPages()).isGreaterThanOrEqualTo(2);
        assertThat(page.getNumber()).isZero();
        assertThat(page.getContent()).hasSize(2);
    }

    @Test
    void test_DuplicateProductNameIsRejectedByDatabase() {
        productRepository.saveAndFlush(new Product("Constraint Test Product", "pcs"));

        assertThatThrownBy(() ->
                productRepository.saveAndFlush(new Product("Constraint Test Product", "box")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
