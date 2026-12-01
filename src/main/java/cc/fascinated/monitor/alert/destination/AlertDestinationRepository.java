package cc.fascinated.monitor.alert.destination;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** JPA repository for users' notification destinations. */
public interface AlertDestinationRepository extends JpaRepository<AlertDestinationRow, Long> {

    /** The user's destinations, oldest first. */
    List<AlertDestinationRow> findByUserIdOrderByIdAsc(long userId);

    /** A destination, provided it belongs to the user. */
    Optional<AlertDestinationRow> findByIdAndUserId(long id, long userId);

    /** How many destinations the user has, for the per-user limit. */
    long countByUserId(long userId);
}
