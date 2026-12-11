package cvb.backend.repository;

import cvb.backend.model.Part;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PartRepository extends JpaRepository<Part, Long> {
    List<Part> findByActiveTrueOrderByNameAsc();
    @Query("select p from Part p where (:search is null or lower(p.name) like lower(concat('%', :search, '%')) or lower(coalesce(p.sku, '')) like lower(concat('%', :search, '%')) or lower(coalesce(p.category, '')) like lower(concat('%', :search, '%'))) and (:lowOnly = false or p.quantityInStock <= p.minStockThreshold) order by p.name asc")
    List<Part> searchParts(@Param("search") String search, @Param("lowOnly") boolean lowOnly);
    @Query("select p from Part p where p.active = true and p.quantityInStock <= p.minStockThreshold order by p.name asc")
    List<Part> findLowStock();
    @Query("select count(p) from Part p where p.active = true and p.quantityInStock <= p.minStockThreshold")
    long countLowStock();
    boolean existsBySkuIgnoreCase(String sku);
    Optional<Part> findBySkuIgnoreCase(String sku);
    @Modifying
    @Query("update Part p set p.quantityInStock = p.quantityInStock - :quantity where p.id = :id and p.active = true and p.quantityInStock >= :quantity")
    int deductIfAvailable(@Param("id") Long id, @Param("quantity") int quantity);
    @Modifying
    @Query("update Part p set p.quantityInStock = p.quantityInStock + :quantity where p.id = :id")
    int returnStock(@Param("id") Long id, @Param("quantity") int quantity);
    @Modifying
    @Query("update Part p set p.quantityInStock = p.quantityInStock + :change where p.id = :id and p.quantityInStock + :change >= 0")
    int adjustIfNonNegative(@Param("id") Long id, @Param("change") int change);
}
